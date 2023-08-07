package com.canon.majik.api.utils.player;

import com.canon.majik.api.utils.Globals;
import net.minecraft.network.play.client.CPacketPlayerTryUseItemOnBlock;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class PlayerUtils implements Globals {

    public static boolean isMoving(){
        return mc.gameSettings.keyBindForward.isKeyDown() ||
                mc.gameSettings.keyBindBack.isKeyDown() ||
                mc.gameSettings.keyBindLeft.isKeyDown() ||
                mc.gameSettings.keyBindRight.isKeyDown();
    }

    public static void placeBlock(BlockPos pos, EnumFacing face, EnumHand hand, boolean packet){
        if(packet){
            mc.player.connection.sendPacket(new CPacketPlayerTryUseItemOnBlock(pos, face, hand,0,0,0));
        }else{
            mc.playerController.processRightClickBlock(mc.player,mc.world,pos,face,new Vec3d(pos.getX(), pos.getY(), pos.getZ()),hand);
        }
    }
}
