package net.hellheim.aerogel.common.behavior;

import net.hellheim.aerogel.custom.behavior.BehaviorArgs;

public final class CommonArgs {
	
	public static BehaviorArgs empty() {
		return Empty.INSTANCE;
	}
	
	private record Empty() implements BehaviorArgs {
		public static final Empty INSTANCE = new Empty();
	}
	
	private CommonArgs() {
	}
}
