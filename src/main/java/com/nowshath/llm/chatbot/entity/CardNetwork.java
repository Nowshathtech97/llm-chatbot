
package com.nowshath.llm.chatbot.entity;

/**
 * Card network / scheme of a credit card. Only the last four digits are ever
 * stored, never the full number.
 */
public enum CardNetwork {

    VISA,

    MASTERCARD,

    RUPAY,

    AMEX,

    OTHER
}
