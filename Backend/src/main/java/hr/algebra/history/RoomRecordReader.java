package hr.algebra.history;

import hr.algebra.dto.RoomRecordResponse;

// Reads the record (details + transcript) of one room for a user
public interface RoomRecordReader {

    RoomRecordResponse read(Long userId, Long roomId);
}
