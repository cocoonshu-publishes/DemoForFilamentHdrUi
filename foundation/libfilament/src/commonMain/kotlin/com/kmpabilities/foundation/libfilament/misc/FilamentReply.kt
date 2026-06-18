package com.kmpabilities.foundation.libfilament.misc

/**
 *
 */
interface FilamentReply<R> {
    /**
     *
     */
    val result: R?

    /**
     *
     */
    fun success(replyResult: R)

    /**
     *
     */
    fun fail()
}