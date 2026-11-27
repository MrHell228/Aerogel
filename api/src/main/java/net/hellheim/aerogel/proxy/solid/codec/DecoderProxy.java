package net.hellheim.aerogel.proxy.solid.codec;

import com.mojang.serialization.Decoder;

public interface DecoderProxy<T> {
	
	Decoder<? extends T> codec();
}
