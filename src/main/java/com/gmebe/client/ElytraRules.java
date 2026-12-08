package com.gmebe.client;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ElytraRules {
	private ElytraRules() {
	}

	/**
	 * True if the chest slot holds an elytra (Items.ELYTRA) or any other item with the glider component,
	 * i.e. anything vanilla's WingsLayer would draw as wings.
	 */
	public static boolean isWearingElytra(ItemStack chest) {
		return chest != null && !chest.isEmpty() && (chest.is(Items.ELYTRA) || chest.has(DataComponents.GLIDER));
	}
}
