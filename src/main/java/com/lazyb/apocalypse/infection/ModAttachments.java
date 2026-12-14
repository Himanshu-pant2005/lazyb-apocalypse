package com.lazyb.apocalypse.infection;

import com.lazyb.apocalypse.LazybApocalypse;
import com.lazyb.apocalypse.state.WorldState;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class ModAttachments {
	public static final AttachmentType<InfectionData> INFECTION = AttachmentRegistry.create(
			LazybApocalypse.id("infection"), builder -> builder.persistent(InfectionData.CODEC));
	public static final AttachmentType<WorldState> WORLD_STATE = AttachmentRegistry.create(
			LazybApocalypse.id("world_state"), builder -> builder.persistent(WorldState.CODEC));

	private ModAttachments() {
	}

	public static void init() {
		// Loading this class registers the attachment types.
	}
}
