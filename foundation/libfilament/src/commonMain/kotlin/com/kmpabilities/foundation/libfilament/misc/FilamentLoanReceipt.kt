/*******************************************************************************
 * Copyright (C), 2019-2029, OPLUS Mobile Comm Corp., Ltd
 * All rights reserved.
 *
 * File: - FilamentLoanReceipt.kt
 * Description:
 *
 * Version: 1.0
 * Date: 2026/6/4
 * Author: Cocoonshu
 * ------------------------------- Revision History: ---------------------------
 * <author>         <date>        <version>     <desc>
 * -----------------------------------------------------------------------------
 * Cocoonshu        2026/6/4     1.0           create this module
 ******************************************************************************/
package com.kmpabilities.foundation.libfilament.misc

/**
 *
 */
interface FilamentLoanReceipt<R> {
    /**
     *
     */
    val payload: R?

    /**
     *
     */
    fun returnBack()
}