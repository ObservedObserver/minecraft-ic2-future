package dev.firearms.client;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Project the shot into the active hand pass, then intersect the actual lens aperture. */
public final class ReflexProjection {
    private ReflexProjection() {}

    public static Vector3f lensPoint(Matrix4fc modelView, Matrix4fc handPose,
                                    Matrix4fc worldToView, Matrix4fc worldProjection,
                                    float handFov, Vector3fc worldShot, float apertureY) {
        // Vanilla puts inverse camera rotation in handPose; Iris supplies a camera-local pose.
        // Combining the active model-view with that pose works in both paths, without detecting Iris.
        var inverse = new Matrix4f(modelView).mul(handPose).invert();
        var ray = worldToView.transformDirection(worldShot, new Vector3f());
        if (!ray.isFinite() || ray.z >= -1e-5f) return null;
        // World ADS FOV and hand FOV differ. Match their screen coordinates, not their raw angles.
        float projectionScale = worldProjection.m11() * (float)Math.tan(Math.toRadians(handFov) * .5);
        ray.x *= projectionScale;
        ray.y *= projectionScale;
        var origin = inverse.transformPosition(new Vector3f()).mul(16);
        var direction = inverse.transformDirection(ray);
        if (!origin.isFinite() || !direction.isFinite() || Math.abs(direction.z) < 1e-5f) return null;
        float z = 2.62f, t = (z - origin.z) / direction.z;
        if (!Float.isFinite(t) || t <= 0) return null;
        float x = origin.x + direction.x * t, y = origin.y + direction.y * t;
        float dy = y - apertureY;
        // Keep the dot inside the lens even when the weapon moves independently of the camera.
        if (x*x/(.48f*.48f) + dy*dy/(.32f*.32f) > 1) return null;
        return new Vector3f(x,y,z);
    }
}
