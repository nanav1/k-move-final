package com.jpoparchive.back.member.dto;

import com.jpoparchive.back.member.entity.Favorite;

// 즐겨찾기 응답
public record FavoriteResponse(

        String artistId,
        String artistName,
        String artistImageUrl,
        boolean notificationEnabled

) {

    public static FavoriteResponse from(Favorite favorite) {

        return new FavoriteResponse(
                favorite.getArtist().getArtistId(),
                favorite.getArtist().getName(),
                favorite.getArtist().getImageUrl(),
                favorite.isNotificationEnabled()
        );
    }
}