package com.lazyb.apocalypse.infection;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Saved on each infected animal. */
public record InfectionData(boolean aggressive, long infectedAtGameTime) {
	public static final Codec<InfectionData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.BOOL.fieldOf("aggressive").forGetter(InfectionData::aggressive),
			Codec.LONG.fieldOf("infected_at").forGetter(InfectionData::infectedAtGameTime)
	).apply(i, InfectionData::new));
}
