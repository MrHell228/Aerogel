package net.hellheim.aerogel.bridge;

import java.util.function.DoubleUnaryOperator;

public interface AttributeBridge {
	
	void aerogel$bridge$modifyBase(DoubleUnaryOperator modifier);

    void aerogel$bridge$setCustom();
}
