package net.hellheim.aerogel.proxy.solid.codec;

import com.mojang.serialization.Codec;

public interface CodecProxy<T> extends EncoderProxy<T>, DecoderProxy<T> {
	
	@Override
	Codec<T> codec();
}
