package de.teamlapen.vampirism.entity;

import java.util.List;

import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import de.teamlapen.vampirism.entity.player.VampirePlayer;

public class EntityBlindingBat extends EntityBat {

	/** Local density cap (same AABB style as DifficultyCalculator local player sample). */
	private static final int MAX_LOCAL_BATS = 15;
	private static final int LOCAL_BAT_RADIUS = 32;

	private boolean restrictLiveSpan;
	public EntityBlindingBat(World p_i1680_1_) {
		super(p_i1680_1_);
	}

	@Override
	public void onUpdate() {
		super.onUpdate();
		if (restrictLiveSpan&&this.ticksExisted > 600) {
			this.attackEntityFrom(DamageSource.magic, 10F);
		}
		if (!this.worldObj.isRemote) {
			List l = worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox);
			for (Object e : l) {
				if (VampirePlayer.get((EntityPlayer) e).getLevel() == 0) {
					((EntityPlayer) e).addPotionEffect(new PotionEffect(Potion.blindness.id, 40));
				}
			}
		}
	}

	public void restrictLiveSpan(){
		this.restrictLiveSpan=true;
	}

	@Override public boolean getCanSpawnHere() {
		if (!(this.worldObj.checkNoEntityCollision(this.boundingBox)
				&& this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox).isEmpty()
				&& !this.worldObj.isAnyLiquid(this.boundingBox))) {
			return false;
		}
		return countLocalBlindingBats() < MAX_LOCAL_BATS;
	}

	@SuppressWarnings("unchecked")
	private int countLocalBlindingBats() {
		double r = LOCAL_BAT_RADIUS;
		AxisAlignedBB box = AxisAlignedBB.getBoundingBox(posX - r, 0, posZ - r, posX + r, 256, posZ + r);
		List list = this.worldObj.getEntitiesWithinAABB(EntityBlindingBat.class, box);
		return list == null ? 0 : list.size();
	}
}
