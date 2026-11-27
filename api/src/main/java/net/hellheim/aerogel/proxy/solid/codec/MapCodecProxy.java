package net.hellheim.aerogel.proxy.solid.codec;

import com.mojang.serialization.MapCodec;

public interface MapCodecProxy<T> extends MapEncoderProxy<T>, MapDecoderProxy<T> {
	
	@Override
	MapCodec<? extends T> mapCodec();
}
