package com.agritradeinsights.backend.entity.enums;

public enum Season {
    KHARIF,       // Monsoon crop
    RABI,         // Winter crop
    ZAID,         // Summer crop
    SUMMER,
    MONSOON,
    WINTER,
    AUTUMN,
    WHOLE_YEAR,   // For annual data
    OTHER,        // For seasons not fitting standard categories
    UNKNOWN       // When season is not specified or cannot be determined
}
