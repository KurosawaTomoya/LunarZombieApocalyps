package com.lunarzombieapocalyps.rules;

/**
 * Structured decision returned by {@link ApocalypseRuleEngine} with explicit denial reasons.
 */
public record RuleDecision(boolean allowed, Reason reason) {

    public enum Reason {
        ALLOWED_STANDARD_DIG,
        ALLOWED_STANDARD_PLACE,
        DENIED_ABOVE_STANDARD_PLACE_Y,
        ALLOWED_PIGLIN_NETHERRACK,
        ALLOWED_VILLAGER_ANY_HEIGHT_BREAK,
        ALLOWED_VILLAGER_ANY_HEIGHT_PLACE,
        ALLOWED_SPECIAL_UTILITY_BREAK,
        ALLOWED_VEHICLE_BREAK,
        ALLOWED_PURSUIT_TARGET,
        DENIED_OUT_OF_RADIUS,
        DENIED_OUT_OF_PURSUIT_RANGE,
        DENIED_UNSUPPORTED_VARIANT,
        DENIED_PROTECTED_BLOCK,
        DENIED_LIQUID,
        DENIED_AIR_OR_EMPTY,
        DENIED_CONTAINER_PROTECTED,
        DENIED_ABOVE_STANDARD_DIG_Y,
        DENIED_PIGLIN_NON_NETHERRACK,
        DENIED_VARIANT_CANNOT_PLACE,
        DENIED_PLACE_BLOCK_NOT_REPLACEABLE,
        DENIED_PLACE_MATERIAL_PROTECTED_OR_LIQUID,
        DENIED_COMMAND_MINECART_PROTECTED,
        DENIED_INVENTORY_VEHICLE_PROTECTED,
        DENIED_UNSUPPORTED_VEHICLE,
        DENIED_INVALID_GAME_MODE,
        DENIED_BYPASS_PERMISSION,
        DENIED_TARGET_NOT_ALIVE
    }

    public static RuleDecision allow(Reason reason) {
        return new RuleDecision(true, reason);
    }

    public static RuleDecision deny(Reason reason) {
        return new RuleDecision(false, reason);
    }
}
