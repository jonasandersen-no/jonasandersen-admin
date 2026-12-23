package no.jonasandersen.admin.user.adapter.out.user;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface CrudApiTokensDboRepository extends Repository<ApiTokensDbo, UUID> {

  ApiTokensDbo save(ApiTokensDbo token);

  @Modifying
  @Query("delete from ApiTokensDbo token where token.id = :tokenId and token.owner.id = :ownerId")
  int deleteByIdAndOwnerId(@Param("tokenId") UUID tokenId, @Param("ownerId") Long ownerId);

  @Query("select a from ApiTokensDbo a where a.owner.id = ?1")
  List<ApiTokensDbo> findAllByOwnerId(Long ownerId);
}