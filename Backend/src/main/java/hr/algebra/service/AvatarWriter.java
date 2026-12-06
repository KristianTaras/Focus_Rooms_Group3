package hr.algebra.service;

// #Primjena I - Interface segregation principle (see AvatarReader)
public interface AvatarWriter {

    StoredAvatar save(Long userId, String contentType, byte[] data);

    void delete(Long userId);
}
