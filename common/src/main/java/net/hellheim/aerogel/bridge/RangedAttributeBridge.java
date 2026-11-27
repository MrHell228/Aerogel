package net.hellheim.aerogel.bridge;

import java.util.function.DoubleUnaryOperator;

public interface RangedAttributeBridge extends AttributeBridge {
	
	void aerogel$bridge$modifyMin(DoubleUnaryOperator modifier);
	
	void aerogel$bridge$modifyMax(DoubleUnaryOperator modifier);
}
