package com.example.spendtracker.domain.parser

import com.example.spendtracker.domain.model.Transaction

interface ParserStrategy {
    fun canParse(sender: String, body: String): Boolean
    fun parse(sender: String, body: String, timestamp: Long): Transaction?
}
