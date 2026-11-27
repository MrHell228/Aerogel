package net.hellheim.aerogel.custom.behaviour;

public interface BehaviourLayer {
	
	BehaviourLayer TOP = new BehaviourLayer() {
		
		@Override
		public String toString() {
			return "BehaviourLayer#TOP";
		}
	};
}
