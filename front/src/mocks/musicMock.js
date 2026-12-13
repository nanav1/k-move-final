// ========================================
// 아티스트 테스트 데이터
// ========================================

export const mockArtists = [
    {
        artistId: "artist-1",
        name: "YOASOBI",
        aliases: ["요아소비", "ヨアソビ"],
        country: "일본",
        startYear: 2019,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-2",
        name: "スピッツ",
        aliases: ["스피츠", "Spitz"],
        country: "일본",
        startYear: 1987,
        imageUrl: null,
        isFavorite: false
    }
];


// ========================================
// 앨범 테스트 데이터
// ========================================

export const mockAlbums = [
    {
        albumId: "album-1",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "THE BOOK",
        releaseDate: "2021-01-06",
        type: "EP",
        imageUrl: null
    },
    {
        albumId: "album-2",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "群青",
        releaseDate: "2020-09-01",
        type: "Single",
        imageUrl: null
    },
    {
        albumId: "album-3",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "アイドル",
        releaseDate: "2023-04-12",
        type: "Single",
        imageUrl: null
    }
];


// ========================================
// 곡 테스트 데이터
// ========================================

export const mockSongs = [
    {
        songId: "song-1",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "群青",
        aliases: ["군청"],
        releaseDate: "2020-09-01",
        duration: 248,
        imageUrl: null
    },
    {
        songId: "song-2",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "夜に駆ける",
        aliases: ["밤을 달리다"],
        releaseDate: "2019-12-15",
        duration: 258,
        imageUrl: null
    },
    {
        songId: "song-3",
        artistId: "artist-2",
        artistName: "スピッツ",
        title: "群青",
        aliases: ["군청"],
        releaseDate: "2007-08-01",
        duration: null,
        imageUrl: null
    }
];


// ========================================
// 앨범 수록곡 테스트 데이터
// ========================================

export const mockTracks = [
    {
        albumId: "album-1",
        songId: "song-1",
        trackNumber: 6
    },
    {
        albumId: "album-1",
        songId: "song-2",
        trackNumber: 8
    },
    {
        albumId: "album-2",
        songId: "song-1",
        trackNumber: 1
    }
];