package com.farmlink.model;

/** Order life cycle: PLACED -> CONFIRMED -> READY -> COMPLETED. CANCELLED is possible before READY. */
public enum OrderStatus { PLACED, CONFIRMED, READY, COMPLETED, CANCELLED }
