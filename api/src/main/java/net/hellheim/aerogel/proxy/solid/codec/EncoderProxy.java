package net.hellheim.aerogel.proxy.solid.codec;

import com.mojang.serialization.Encoder;

public interface EncoderProxy<T> {
	
	Encoder<? extends T> codec();
}
