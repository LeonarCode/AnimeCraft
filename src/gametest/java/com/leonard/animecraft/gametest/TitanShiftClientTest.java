package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.SkyCorpsEntity;
import com.leonard.animecraft.titan.TitanForm;
import com.leonard.animecraft.titan.TitanShift;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Totoong pindot: singsing, suntok, hampas, lakad, at G; saka ang pagdating ng Sky Corps. */
final class TitanShiftClientTest {
    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("time set 2000");
        world.getServer().runCommand("gamerule spawn_mobs false");
        world.getServer().runCommand("tp @a 0 -60 0 0 0");
        world.getServer().runCommand("item replace entity @a hotbar.0 with animecraft:shifter_ring");
        context.getInput().lookAt(0, 0);
        context.waitTicks(10);
        context.takeScreenshot("shift_a_item");
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(7);
        context.takeScreenshot("shift_b_bite");
        context.waitTicks(6);
        context.takeScreenshot("shift_c_bolt");
        context.waitTicks(14);
        context.takeScreenshot("shift_d_roar");
        context.waitTicks(30);
        check(shifted(context), "the ring must turn the player into a titan");
        context.takeScreenshot("shift_e_front");
        context.getInput().lookAt(60, 10);
        context.waitTicks(4);
        context.takeScreenshot("shift_f_side");
        context.getInput().lookAt(0, 0);
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.takeScreenshot("shift_g_back");

        world.getServer().runCommand("summon animecraft:stonehide_titan 0 -60 9 {NoAI:1b,Rotation:[180f,0f]}");
        world.getServer().runCommand("fill -12 -60 6 -8 -53 7 minecraft:bricks");
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.getInput().lookAt(20, 5);
        context.waitTicks(3);
        context.takeScreenshot("shift_h_vs_stonehide");
        context.getInput().lookAt(0, 10);
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(6);
        context.takeScreenshot("shift_i_punch_right");
        context.waitTicks(14);
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(4);
        context.takeScreenshot("shift_j_punch_left");
        context.waitTicks(14);

        camera(context, CameraType.FIRST_PERSON);
        context.waitTicks(4);
        context.takeScreenshot("shift_k_first");
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(6);
        context.takeScreenshot("shift_l_first_punch");
        context.waitTicks(14);
        world.getServer().runCommand("kill @e[type=animecraft:stonehide_titan]");
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.waitTicks(25);
        world.getServer().runCommand("fill -12 -60 6 -8 -53 7 minecraft:air");
        context.getInput().lookAt(50, 5);
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(6);
        context.takeScreenshot("shift_l_punch_side");
        context.waitTicks(14);
        camera(context, CameraType.FIRST_PERSON);
        context.getInput().lookAt(0, 45);
        context.waitTicks(25);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(11);
        context.takeScreenshot("shift_m_first_raise");
        context.waitTicks(6);
        context.takeScreenshot("shift_n_first_smash");
        context.waitTicks(100);
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.getInput().lookAt(60, 8);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(11);
        context.takeScreenshot("shift_o_raise");
        context.waitTicks(6);
        context.takeScreenshot("shift_p_smash");
        context.waitTicks(20);
        int crater = context.computeOnClient(client -> {
            int air = 0;
            for (BlockPos pos : BlockPos.betweenClosed(-3, -61, 4, 3, -61, 12)) {
                air += client.level.getBlockState(pos).isAir() ? 1 : 0;
            }
            return air;
        });
        check(crater > 5, "the smash must leave a crater, blocks " + crater);

        // Totoong lakad sa puntas ng punong dahon.
        world.getServer().runCommand("tp @a 40 -60 0 0 0");
        world.getServer().runCommand("fill 36 -56 5 44 -52 9 minecraft:oak_leaves");
        context.waitTicks(10);
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(22);
        context.takeScreenshot("shift_q_walk");
        context.waitTicks(18);
        context.getInput().releaseKey(options -> options.keyUp);
        Vec3 at = context.computeOnClient(client -> client.player.position());
        check(at.z > 10, "leaves must not stop the titan, z " + at.z);

        // Ang catch.
        world.getServer().runCommand("tp @a 80 -60 0 0 0");
        context.waitTicks(20);
        world.getServer().runOnServer(server -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            if (TitanShift.callSquad(player, 14, 18) != 3) {
                throw new AssertionError("three soldiers must come");
            }
        });
        camera(context, CameraType.THIRD_PERSON_BACK);
        context.getInput().lookAt(0, 15);
        boolean hooked = false;
        for (int i = 0; i < 100 && !hooked; i++) {
            context.waitTicks(2);
            hooked = context.computeOnClient(client -> client.level.getEntitiesOfClass(SkyCorpsEntity.class,
                            client.player.getBoundingBox().inflate(12)).stream()
                    .anyMatch(soldier -> soldier.cableTarget() == client.player && soldier.getY() > client.player.getY() + 3));
        }
        check(hooked, "soldiers must fly on the cable to the titan");
        context.takeScreenshot("shift_r_corps");
        context.waitTicks(10);
        context.takeScreenshot("shift_s_corps");
        camera(context, CameraType.FIRST_PERSON);
        context.takeScreenshot("shift_t_corps_first");
        context.waitTicks(60);
        check(world.getServer().computeOnServer(server ->
                TitanShift.health(server.getPlayerList().getPlayers().getFirst())) < TitanShift.MAX_HEALTH, "the squad must hurt the titan");

        camera(context, CameraType.THIRD_PERSON_BACK);
        context.getInput().pressKey(InputConstants.KEY_G);
        context.waitTicks(4);
        context.takeScreenshot("shift_u_revert");
        check(!shifted(context), "G must turn the titan back into a human");
        context.waitTicks(90);
        check(context.computeOnClient(client -> client.player.getHealth() == client.player.getMaxHealth()), "the human must be unhurt");
        context.takeScreenshot("shift_v_human");
    }

    private static boolean shifted(ClientGameTestContext context) {
        return context.computeOnClient(client -> TitanShift.isShifted(client.player)
                && client.player.getAttached(TitanShift.FORM).action() == TitanForm.Action.IDLE);
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(client -> client.options.setCameraType(type));
        context.waitTicks(2);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
