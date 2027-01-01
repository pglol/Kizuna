package net.pglol.katamod.client;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.pglol.katamod.Car;
import net.pglol.katamod.CarShape;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Draws the cars: the metal, then the lamps that are lit, then the glass. */
final class CarView extends EntityRenderer<Car> {
    private static final Identifier SHEET = Identifier.of("kata", "textures/entity/car.png");
    private static final Map<String, CarMesh> MESHES = new HashMap<>();
    /** The dented ones, each made again when it's hit; gone with the car. */
    private static final Map<Car, Dented> DENTED = new WeakHashMap<>();
    private record Dented(NbtCompound of, int far, CarMesh mesh) { }

    static void init() {
        EntityRendererRegistry.register(Car.TYPE, CarView::new);
        EntityRendererRegistry.register(net.pglol.katamod.Seats.SEAT, net.minecraft.client.render.entity.EmptyEntityRenderer::new); // (nothing to see, but the game stops without one)
    }

    /** Whoever's at the wheel: a player's own model, a little smaller and slimmer, to fit. */
    private final PlayerEntityModel<AbstractClientPlayerEntity> driver;
    private static final String[] FACES = {"alex", "ari", "efe", "kai", "makena", "noor", "steve", "sunny", "zuri"};

    private void driver(Car car, CarMesh mesh, MatrixStack m, VertexConsumerProvider to, int light) {
        PlayerEntityModel<?> p = driver;
        float turn = car.steering();
        p.setVisible(true);
        for (var part : new net.minecraft.client.model.ModelPart[] {p.head, p.body, p.leftArm, p.rightArm, p.leftLeg, p.rightLeg}) part.resetTransform();
        p.head.yaw = MathHelper.clamp(-turn * 1.2f, -.6f, .6f);
        p.head.pitch = .06f;
        p.leftArm.pitch = -.98f - turn * .35f;
        p.rightArm.pitch = -.98f + turn * .35f;
        p.leftArm.yaw = .22f;
        p.rightArm.yaw = -.22f;
        p.leftLeg.pitch = p.rightLeg.pitch = -1.42f;
        p.leftLeg.yaw = -.1f;
        p.rightLeg.yaw = .1f;
        p.hat.copyTransform(p.head);
        p.jacket.copyTransform(p.body);
        p.leftSleeve.copyTransform(p.leftArm);
        p.rightSleeve.copyTransform(p.rightArm);
        p.leftPants.copyTransform(p.leftLeg);
        p.rightPants.copyTransform(p.rightLeg);
        m.push();
        m.translate(CarMesh.SEAT_X, mesh.seatY() + .11 - .751 * .66, mesh.seatZ() - .02);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
        m.scale(-.6f, -.66f, .64f);
        m.translate(0, -1.501f, 0);
        Identifier face = Identifier.ofVanilla("textures/entity/player/slim/" + FACES[Math.floorMod(car.getUuid().hashCode(), FACES.length)] + ".png");
        p.render(m, to.getBuffer(RenderLayer.getEntityCutoutNoCull(face)), light, OverlayTexture.DEFAULT_UV, -1);
        m.pop();
    }

    private CarView(EntityRendererFactory.Context c) {
        super(c);
        driver = new PlayerEntityModel<>(c.getPart(EntityModelLayers.PLAYER_SLIM), true);
        driver.child = false;
    }

    @Override public Identifier getTexture(Car c) { return SHEET; }

    @Override
    public void render(Car car, float yaw, float dt, MatrixStack m, VertexConsumerProvider to, int light) {
        double away = dispatcher.getSquaredDistanceToCamera(car);
        int far = away < 16 * 16 ? 0 : away < 44 * 44 ? 1 : 2;
        CarShape s = car.shape();
        CarMesh mesh = MESHES.computeIfAbsent(s.name + far, k -> new CarMesh(s, far));
        NbtCompound hurt = car.hurt();
        if (hurt.getByteArray("d").length > 0) {
            Dented d = DENTED.get(car);
            if (d == null || d.of != hurt || d.far != far) DENTED.put(car, d = new Dented(hurt, far, mesh.dented(car.dents())));
            mesh = d.mesh;
        }
        int broken = car.broken();
        m.push();
        m.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(MathHelper.lerpAngleDegrees(dt, car.prevYaw, car.getYaw())));
        m.multiply(RotationAxis.NEGATIVE_X.rotation(MathHelper.lerp(dt, car.prevClimb, car.climb))); // flat on the road, whichever way it lies
        m.multiply(RotationAxis.POSITIVE_Z.rotation(MathHelper.lerp(dt, car.prevBank, car.bank)));
        float tip = MathHelper.lerp(dt, car.prevTip, car.tip); // heaved up, over the wheels on the far side
        if (tip != 0) {
            double over = tip > 0 ? -s.track : s.track;
            m.translate(over, 0, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotation(tip));
            m.translate(-over, 0, 0);
        }
        MatrixStack.Entry[] wheel = new MatrixStack.Entry[4], part = new MatrixStack.Entry[16];
        float spin = MathHelper.lerp(dt, car.prevRoll, car.roll);
        for (int i = 0; i < 4; i++) {
            m.push();
            float side = i % 2 == 0 ? 1 : -1;
            m.translate(side * (s.track - s.tyre / 2), s.r, i < 2 ? s.front : s.rear);
            if (i < 2) m.multiply(RotationAxis.POSITIVE_Y.rotation(car.steering()));
            m.multiply(RotationAxis.POSITIVE_X.rotation(spin));
            if (side < 0) m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
            wheel[i] = m.peek().copy();
            m.pop();
        }
        m.translate(0, s.r, 0); // the body, on its springs
        m.multiply(RotationAxis.NEGATIVE_X.rotation(MathHelper.lerp(dt, car.prevPitch, car.pitch)));
        m.multiply(RotationAxis.POSITIVE_Z.rotation(MathHelper.lerp(dt, car.prevLean, car.lean)));
        m.translate(0, -s.r, 0);
        java.util.Arrays.fill(part, m.peek().copy());
        if (far < 2 && car.driven()) driver(car, mesh, m, to, light);
        if ((broken >> Car.BONNET & 1) != 0) part[CarMesh.BONNET] = hinge(m, 0, s.deck(s.wsBase), s.wsBase + .08, RotationAxis.NEGATIVE_X.rotationDegrees(48));
        if (car.bootOpen() && s.name.equals("van")) part[CarMesh.BOOT] = part[CarMesh.BACKLIGHT] = hinge(m, 0, s.roof - .04, s.rwBase, RotationAxis.POSITIVE_X.rotationDegrees(98));
        for (int i = 0; i < 2; i++) {
            int f = i == 0 ? 1 : -1;
            if ((broken >> Car.DOORS + i & 1) != 0) part[CarMesh.DOOR_L + i] = part[CarMesh.PANE_DL + i] = part[CarMesh.MIRROR_L + i] = hinge(m, f * s.w, 0, s.doors[0], RotationAxis.POSITIVE_Y.rotationDegrees(-f * 38));
            else if ((broken >> Car.MIRRORS + i & 1) != 0) part[CarMesh.MIRROR_L + i] = hinge(m, f * s.foot, s.deck(s.doors[0]), s.doors[0], RotationAxis.POSITIVE_Z.rotationDegrees(-f * 65));
        }
        double[] h = mesh.helm();
        m.push();
        m.translate(h[0], h[1], h[2]);
        m.multiply(RotationAxis.POSITIVE_X.rotation(.45f));
        m.multiply(RotationAxis.NEGATIVE_Z.rotation(car.steering() * 3));
        part[CarMesh.STEER] = m.peek().copy();
        m.pop();
        m.pop();

        long day = car.getWorld().getTimeOfDay() % 24000;
        boolean night = car.driven() && day > 12500 && day < 23400, left = car.blinks(true), right = car.blinks(false);
        for (int pass = 0; pass < 3; pass++) {
            VertexConsumer v = to.getBuffer(pass == 0 ? RenderLayer.getEntityCutoutNoCull(SHEET) : pass == 1 ? RenderLayer.getEntityTranslucentEmissive(SHEET) : RenderLayer.getEntityTranslucent(SHEET));
            for (int i = 0; i < mesh.n; i++) {
                int kind = mesh.kind[i], p = mesh.part[i];
                boolean glass = kind == CarMesh.GLASS || kind == CarMesh.SHINE, on = false;
                if (glass != (pass == 2)) continue;
                int o = i * 4 * CarMesh.STRIDE, rgb = kind == CarMesh.PAINT ? car.paint() : CarMesh.RGB[kind], alpha = 255;
                if (kind == CarMesh.HEAD || kind == CarMesh.TAIL || kind == CarMesh.AMBER || kind == CarMesh.SIGN && s.taxi) {
                    boolean l = mesh.at[o] > 0;
                    if (kind != CarMesh.SIGN && (broken >> Car.LAMPS + (mesh.at[o + 2] > 0 ? 0 : 2) + (l ? 0 : 1) & 1) != 0) rgb = 0x3A3B40;
                    else {
                        on = kind == CarMesh.AMBER ? l ? left : right : kind == CarMesh.TAIL ? car.braked() || night : night;
                        if (on) rgb = kind == CarMesh.HEAD ? 0xFFF6DC : kind == CarMesh.TAIL ? car.braked() ? 0xFF4A3C : 0xC23A36 : kind == CarMesh.AMBER ? 0xFFB347 : 0xFFF6D0;
                    }
                }
                if (on != (pass == 1)) continue;
                int pane = p == CarMesh.SCREEN ? 0 : p == CarMesh.BACKLIGHT ? 1 : p >= CarMesh.PANE_L && p <= CarMesh.PANE_DR ? p - CarMesh.PANE_L + 2 : -1;
                if (pane >= 0) {
                    int state = broken >> pane * 2 & 3;
                    if (state == 2) continue;
                    if (glass) alpha = kind == CarMesh.SHINE ? 34 : 125;
                    if (glass && state == 1) { alpha = 190; rgb = (i * 7919 >> 3 & 1) == 0 ? 0xE4ECEE : 0xC3D0D4; } // crazed
                }
                for (int w = 0; w < (p == CarMesh.WHEEL ? 4 : 1); w++) {
                    MatrixStack.Entry e = p == CarMesh.WHEEL ? wheel[w] : part[p];
                    for (int k = 0; k < 4; k++) {
                        int q = o + k * CarMesh.STRIDE;
                        float t = on ? 1 : mesh.at[q + 8];
                        v.vertex(e, mesh.at[q], mesh.at[q + 1], mesh.at[q + 2]).color(shade(rgb >> 16, t), shade(rgb >> 8, t), shade(rgb, t), alpha).texture(mesh.at[q + 6], mesh.at[q + 7])
                                .overlay(OverlayTexture.DEFAULT_UV).light(on ? 0xF000F0 : light).normal(e, mesh.at[q + 3], mesh.at[q + 4], mesh.at[q + 5]);
                    }
                }
            }
        }
        super.render(car, yaw, dt, m, to, light);
    }

    private static int shade(int c, float t) {
        return Math.min(255, (int) ((c & 255) * t));
    }

    private static MatrixStack.Entry hinge(MatrixStack m, double x, double y, double z, org.joml.Quaternionf q) {
        m.push();
        m.translate(x, y, z);
        m.multiply(q);
        m.translate(-x, -y, -z);
        MatrixStack.Entry e = m.peek().copy();
        m.pop();
        return e;
    }
}
