
package com.nowshath.llm.chatbot.entity;

/**
 * Lifecycle status of a registered credit card. Inactive cards are kept for
 * history but excluded from active utilisation warnings.
 */
public enum CardStatus {

    ACTIVE,

    INACTIVE
}
