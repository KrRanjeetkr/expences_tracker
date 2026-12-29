package com.rupeeledger.app.domain.model

data class SyncResult(
    val scannedCount: Int,
    val parsedCount: Int,
    val insertedCount: Int,
    val skippedDuplicates: Int
)
