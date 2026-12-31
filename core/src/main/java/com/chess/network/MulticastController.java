package com.chess.network;

public interface MulticastController {
    void acquireMulticastLock();
    void releaseMulticastLock();
}
