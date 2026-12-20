// Adapter bridging multi-model JSON actions into Joyride's Skydive commands.mjs batch format.
// Drop into kernel/runtime/skydive/ alongside android.mjs and commands.mjs.

const ALLOWED_TYPES = new Set([
  'computer.move',
  'computer.click',
  'computer.drag',
  'computer.scroll',
  'computer.text',
  'computer.press',
  'computer.hotkey',
  'computer.sleep',
  'computer.ink',
  'computer.annotations.clear',
  'computer.hangup',
]);

/**
 * Converts a normalized multi-model decision payload into a validated
 * Skydive `computer.commands` batch ready for `commands.mjs#receive()`.
 */
export function toSkydiveBatch(decision, { batchSeq, frameStamp, prefix = 'mm' }) {
  if (!decision || !Array.isArray(decision.commands)) {
    throw new Error('Multi-model decision must contain a commands array');
  }

  const updates = [];
  let index = 0;

  for (const command of decision.commands) {
    if (!command || !ALLOWED_TYPES.has(command.type)) {
      continue;
    }
    const id = `${prefix}-${batchSeq}-${index++}`;
    const terminal = command.type === 'computer.hangup';
    updates.push({
      op: 'ready',
      command_id: id,
      frame_stamp: frameStamp,
      terminal,
      command,
    });
    if (terminal) break;
  }

  return {
    type: 'computer.commands',
    batch_seq: batchSeq,
    updates,
  };
}

/**
 * Clamps pointer coordinates inside the active Android display capture bounds.
 */
export function clampCommand(command, frame) {
  if (!frame || typeof command !== 'object') return command;
  const maxX = Math.max(0, frame.width - 1);
  const maxY = Math.max(0, frame.height - 1);

  if (command.type === 'computer.move' || command.type === 'computer.drag') {
    return {
      ...command,
      x: Math.min(maxX, Math.max(0, Math.round(command.x))),
      y: Math.min(maxY, Math.max(0, Math.round(command.y))),
    };
  }
  return command;
}
