package com.toolskins.client.skin;

import com.toolskins.client.anim.HandAnimator.AttackAnim;
import com.toolskins.client.anim.HandAnimator.InspectAnim;
import com.toolskins.client.anim.HandAnimator.MineAnim;
import com.toolskins.client.config.GlintMode;

/** Анимации встроенных скинов: по одному символу на скин, порядок как в ToolCategory. */
final class SkinAnims {
	private static final String[] ATTACK = {
			"TDTDDDHHTDHDDHDDHWUHUDHHH",
			"UWHTUWTUHSHHWSUHSTWWTUWTS",
			"HUHHHUHUSHHDDHDDHUUUSHHUH",
			"TTHHHHHHUUTTHTTTHHHHTHUTT",
			"UHHUUTUUUUUUUHUHUUUUUUUUU"};
	private static final String[] MINE = {
			"JJJJLLPPDPLLPPPLPDPLJLPPP",
			"DDDDDDDDDDDDDDDDDDDDDDDDD",
			"PPPPPDPPDPPCCPLLPLDDDDPPP",
			"DDLLLLPPDDDDDDDLDPDDDDDDD",
			"DDLDDDPDDDDDDDDPDDDDDDDDD"};
	private static final String[] GLINT = {
			"-F-P---P-RRFP---PF-P-P-R-",
			"PPPI-F---P--PR-PPF----PFR",
			"P-F-F-RP----FF--RF--R-PF-",
			"P---FR-F----PP-F--PFI-PPR",
			"PRF---PIPPF-----PIPP-P---"};
	private static final String[] INSPECT = {
			"RRRRFFEEFTFEEEEREEERREREE",
			"TTTTTTTTTTTTTTTTTTTTTTTTT",
			"EEEEEEEEEEERRERREEEEEEEEE",
			"FFFFFFFFFFFFFFFFFFFFFFFFF",
			"FFFEFEEEFFFFFFFFFFFFFFFFF"};

	private SkinAnims() {
	}

	static AttackAnim attack(ToolCategory category, int number) {
		return switch (ATTACK[category.ordinal()].charAt(number - 1)) {
			case 'T' -> AttackAnim.THRUST;
			case 'U' -> AttackAnim.UPPERCUT;
			case 'W' -> AttackAnim.DOUBLE_SLASH;
			case 'S' -> AttackAnim.SPIN_360;
			case 'H' -> AttackAnim.HEAVY_SLAM;
			default -> AttackAnim.DEFAULT;
		};
	}

	static MineAnim mine(ToolCategory category, int number) {
		return switch (MINE[category.ordinal()].charAt(number - 1)) {
			case 'J' -> MineAnim.JACKHAMMER;
			case 'L' -> MineAnim.LASER_CUT;
			case 'C' -> MineAnim.CHAINSAW_SAW;
			case 'P' -> MineAnim.HEAVY_PICK;
			default -> MineAnim.DEFAULT;
		};
	}

	static GlintMode glint(ToolCategory category, int number) {
		return switch (GLINT[category.ordinal()].charAt(number - 1)) {
			case 'P' -> GlintMode.PULSE;
			case 'R' -> GlintMode.RAINBOW_FLOW;
			case 'F' -> GlintMode.FIRE_EMBER;
			case 'I' -> GlintMode.FROST_SHIMMER;
			default -> GlintMode.AUTO;
		};
	}

	static InspectAnim inspect(ToolCategory category, int number) {
		return switch (INSPECT[category.ordinal()].charAt(number - 1)) {
			case 'E' -> InspectAnim.CHECK_EDGE;
			case 'R' -> InspectAnim.REV_UP;
			case 'F' -> InspectAnim.FLIP_BALANCE;
			default -> InspectAnim.TWIRL;
		};
	}
}
