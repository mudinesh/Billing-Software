package com.uclean.billing.model;
import java.math.BigDecimal;
public record BillLine(String category, String description, BigDecimal quantity, String unit, BigDecimal rate, BigDecimal amount) {}