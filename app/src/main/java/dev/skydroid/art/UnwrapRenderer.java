// Adapted for Skydroid from nOS setup. Copyright 2026 Fun Limited Liability Company.
// SPDX-License-Identifier: Apache-2.0
package dev.skydroid.art;

import android.opengl.GLSurfaceView;
import java.util.function.Consumer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import static android.opengl.GLES30.*;
import static dev.skydroid.art.SetupGl.*;
import static dev.skydroid.art.UnwrapMotion.ease;
import dev.skydroid.art.SkyView.Scene;

/** The GL thread owns the meshes and programs. No bitmap reads, buffer uploads or mesh creation during a drag. */
final class UnwrapRenderer implements GLSurfaceView.Renderer {
    private final UnwrapMotion motion;
    private final UnwrapMotion.Frame frame = new UnwrapMotion.Frame();
    private final Consumer<String> failed;
    private int model, screen, object, rotation, part, tear, body, face, illumination;
    private int quad, viewport, rect, pulse, floorLight, dotColor;
    private int width, height;
    private Geometry bag, ribbon, cursor, knot, track, thumb;
    private final Scene scene;
    private final UnwrapMotion.ObjectPose toggle = new UnwrapMotion.ObjectPose();
    private int effects;
    private float size, age, speed;
    volatile boolean live;

    UnwrapRenderer(UnwrapMotion motion, Scene scene, Consumer<String> failed) {
        this.scene = scene;
        this.motion = motion;
        this.failed = failed;
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        try {
            model = program(UnwrapShaders.VERTEX, UnwrapShaders.FRAGMENT);
            screen = glGetUniformLocation(model, "screen");
            object = glGetUniformLocation(model, "object");
            rotation = glGetUniformLocation(model, "rotation");
            part = glGetUniformLocation(model, "part");
            tear = glGetUniformLocation(model, "tear");
            body = glGetUniformLocation(model, "body");
            face = glGetUniformLocation(model, "face");
            illumination = glGetUniformLocation(model, "illumination");
            effects = glGetUniformLocation(model, "scene");
            quad = program(UnwrapShaders.QUAD, UnwrapShaders.OVERLAY);
            viewport = glGetUniformLocation(quad, "screen");
            rect = glGetUniformLocation(quad, "rect");
            pulse = glGetUniformLocation(quad, "pulse");
            floorLight = glGetUniformLocation(quad, "floorLight");
            dotColor = glGetUniformLocation(quad, "dotColor");
            boolean needsFoil;
            synchronized (motion) { needsFoil = motion.needsFoil(); }
            bag = ribbon = null;
            if (needsFoil) {
                bag = new Geometry(UnwrapMesh.pouch(false));
                ribbon = new Geometry(UnwrapMesh.pouch(true));
            }
            cursor = new Geometry(UnwrapMesh.cursor());
            if (scene == Scene.SIGN_IN) knot = new Geometry(UnwrapMesh.knot());
            if (scene == Scene.ACCESS) {
                track = new Geometry(UnwrapMesh.capsule(.47f, .49f, .14f));
                thumb = new Geometry(UnwrapMesh.capsule(0f, .411f, .125f));
            }
            glClearColor(0, 0, 0, 1);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        } catch (IllegalStateException e) {
            model = 0;
            failed.accept(e.getMessage());
        }
    }

    @Override public void onSurfaceChanged(GL10 gl, int w, int h) {
        width = w; height = h;
        glViewport(0, 0, w, h);
        size = Math.min(w, h);
        synchronized (motion) {
            motion.resize(w, h);
            switch (scene) {
                case SIGN_IN -> motion.layout(h*.50f, size*.72f);
                case ACCESS -> motion.layout(h*.67f, size*.425f);
                case HOME -> motion.layout(h*.414f, size*.506f);
                case WELCOME -> { /* Layout follows the measured greeting. */ }
            }
        }
    }

    @Override public void onDrawFrame(GL10 gl) {
        if (model == 0) return;
        synchronized (motion) {
            motion.sample(frame);
            age = motion.age();
            speed = motion.angularSpeed();
        }
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        UnwrapMotion.ObjectPose pouch = frame.bag, character = frame.cursor;
        if (scene == Scene.HOME) overlay(width*.5f, height*.5f, size, size, live ? -4 : -3);
        if (frame.glow > 0) {
            float pool = Math.min(width * .54f, height * .41f);
            overlay(width * .5f, frame.floor, pool, pool * .174f, -1 - frame.contact);
        }
        glEnable(GL_DEPTH_TEST);
        glUseProgram(model);
        glUniform3f(screen, width, height, frame.focal);
        glUniform4f(tear, frame.tip, frame.side, frame.strip, frame.mouth);
        if (pouch.radius > 0 && bag != null) {
            // Only a torn bag can show the uncoated inside of a sheet.
            if (frame.cut == 0) glEnable(GL_CULL_FACE);
            draw(bag, pouch, 0);
            if (frame.strip < 1) draw(ribbon, pouch, 1);
        } else if (bag != null) {
            bag.release();
            ribbon.release();
            bag = ribbon = null;
        }
        if (character.radius > 0) {
            glUniform1f(illumination, frame.light);
            if (scene == Scene.SIGN_IN) {
                float exposure = .68f * (ease(.26f,.335f,age) - ease(.335f,.412f,age))
                    + ease(.38f,.515f,age) - .21f * (ease(.50f,.55f,age) - ease(.55f,.645f,age));
                float spin = 6.283f * ease(0,.9f,age) + .115f*(float)Math.sin(age*1.6f) - .03f*speed;
                glUniform4f(effects, exposure, spin, 0, 0);
                frame.lookY += .265f * ease(.12f,.39f,age);
                frame.lookX -= .055f * ease(.12f,.39f,age);
            } else if (scene == Scene.ACCESS) {
                drawSwitch(character);
            }
            glEnable(GL_CULL_FACE);
            glUniform3f(body, frame.squash, frame.taper, frame.bend);
            glUniform4f(face, frame.eyes, frame.rightEye, frame.lookX, frame.lookY);
            if (scene == Scene.SIGN_IN) {
                draw(knot, character, 3);
                glEnable(GL_BLEND);
                glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
            }
            draw(cursor, character, 2);
            glDisable(GL_BLEND);
        }
        glDisable(GL_CULL_FACE);
        glBindVertexArray(0);
        glDisable(GL_DEPTH_TEST);
        if (frame.dotRadius > 0) {
            float size = frame.dotRadius * 6.6f;   // the dot in its inner half, its ripple out to the edge (OVERLAY)
            overlay(frame.dotX, frame.dotY, size, size, frame.pulse);
        }
    }

    /** A demonstration, independent of the real permission. The tip depresses
     * the thumb, follows its spring and then lifts off the glass. */
    private void drawSwitch(UnwrapMotion.ObjectPose character) {
        float t = age % 5;
        float press = ease(.38f,.67f,t) - ease(.84f,1.23f,t);
        float on = ease(.68f,1.09f,t) - ease(4.34f,4.85f,t);
        float rebound = ease(1f,1.12f,t) - ease(1.12f,1.38f,t);
        glUniform4f(effects, 0, 0, on + .045f*rebound, press);
        toggle.place(width*.452f, height*.363f + size*.022f*press, size*.39f,
            -.24f, .19f, .14f - .042f*press);
        glEnable(GL_CULL_FACE);
        draw(track, toggle, 4);
        draw(thumb, toggle, 5);

        character.x += size * (.076f + .142f*on - .09f*press);
        character.y += size * (-.063f*press - .04f*on + .039f*rebound);
        character.z = size*.209f;
        frame.squash += .086f*rebound - .14f*press;
        frame.lookX -= .056f;
        frame.lookY += .049f;
        frame.eyes = frame.rightEye = Math.min(frame.eyes, 1 - .9f*(ease(.61f,.685f,t)-ease(.685f,.82f,t)));
    }

    private void draw(Geometry mesh, UnwrapMotion.ObjectPose pose, int piece) {
        glUniform4f(object, pose.x, pose.y, pose.radius, pose.z);
        glUniformMatrix3fv(rotation, 1, false, pose.rotation, 0);
        glUniform1i(part, piece);
        mesh.draw();
    }

    private void overlay(float x, float y, float w, float h, float phase) {
        glEnable(GL_BLEND);
        glUseProgram(quad);
        glUniform2f(viewport, width, height);
        glUniform4f(rect, x, y, w, h);
        glUniform1f(pulse, phase);
        int c = SetupTokens.COLOR_TEAR_DOT;
        glUniform3f(dotColor, ((c >> 16) & 0xff) / 255f, ((c >> 8) & 0xff) / 255f, (c & 0xff) / 255f);
        if (phase < 0) {
            float spread = frame.cursor.radius / (float) Math.sqrt(Math.max(.5f, frame.squash));
            glUniform3f(floorLight, frame.glow, (frame.cursor.x - x) / w, w / Math.max(1, spread));
        }
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        glDisable(GL_BLEND);
    }
}
