package net.hellheim.aerogel.custom.behavior;

public interface BehaviorLayer {
	
	BehaviorLayer TOP = new BehaviorLayer() {
		
		@Override
		public String toString() {
			return "BehaviorLayer#TOP";
		}
	};
}
