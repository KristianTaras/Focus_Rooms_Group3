package hr.algebra.service;

import java.util.Optional;

// #Primjena I - Interface segregation principle
// Reading and writing avatars are split into two small interfaces (AvatarReader, AvatarWriter)
// instead of one big storage interface. Code that only shows images depends only on reading.
public interface AvatarReader {

    Optional<StoredAvatar> find(Long userId);
}
