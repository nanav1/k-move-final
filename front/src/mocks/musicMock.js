// 프론트엔드 화면 검증용 가데이터 (실제 API 응답 및 정확한 음반 정보가 아님)
// 기존 ID 유지. 일부 수록 관계·날짜·재생 시간은 테스트용 예시.
// imageUrl: null → 이미지 미확보 상태 테스트.

// 아티스트 테스트 데이터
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
    },
    {
        artistId: "artist-3",
        name: "米津玄師",
        aliases: ["요네즈 켄시", "Kenshi Yonezu"],
        country: "일본",
        startYear: 2009,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-4",
        name: "あいみょん",
        aliases: ["아이묭", "Aimyon"],
        country: "일본",
        startYear: 2015,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-5",
        name: "Official髭男dism",
        aliases: ["오피셜히게단디즘", "히게단", "Official HIGE DANdism"],
        country: "일본",
        startYear: 2012,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-6",
        name: "Ado",
        aliases: ["아도", "アド"],
        country: "일본",
        startYear: 2020,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-7",
        name: "King Gnu",
        aliases: ["킹누", "キングヌー"],
        country: "일본",
        startYear: 2013,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-8",
        name: "藤井風",
        aliases: ["후지이 카제", "Fujii Kaze"],
        country: "일본",
        startYear: 2019,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-9",
        name: "Mrs. GREEN APPLE",
        aliases: ["미세스 그린 애플", "미세스"],
        country: "일본",
        startYear: 2013,
        imageUrl: null,
        isFavorite: false
    },
    {
        artistId: "artist-10",
        name: "Vaundy",
        aliases: ["바운디", "バウンディ"],
        country: "일본",
        startYear: 2019,
        imageUrl: null,
        isFavorite: false
    }
];


// 앨범 테스트 데이터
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
        imageUrl: null,
        aliases: ["군청"]
    },
    {
        albumId: "album-3",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "アイドル",
        releaseDate: "2023-04-12",
        type: "Single",
        imageUrl: null,
        aliases: ["아이돌"]
    },
    {
        albumId: "album-4",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "THE BOOK 2",
        releaseDate: "2021-12-01",
        type: "EP",
        imageUrl: null,
        aliases: ["더 북 2"]
    },
    {
        albumId: "album-5",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "THE BOOK 3",
        releaseDate: "2023-10-04",
        type: "EP",
        imageUrl: null,
        aliases: ["더 북 3"]
    },
    {
        albumId: "album-6",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "夜に駆ける",
        releaseDate: "2019-12-15",
        type: "Single",
        imageUrl: null,
        aliases: ["밤을 달리다"]
    },
    {
        albumId: "album-7",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "勇者",
        releaseDate: "2023-09-29",
        type: "Single",
        imageUrl: null,
        aliases: ["용사"]
    },
    {
        albumId: "album-8",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "怪物",
        releaseDate: "2021-01-06",
        type: "Single",
        imageUrl: null,
        aliases: ["괴물"]
    },
    {
        albumId: "album-9",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "ハルジオン",
        releaseDate: "2020-05-11",
        type: "Single",
        imageUrl: null,
        aliases: ["하루지온"]
    },
    {
        albumId: "album-10",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "祝福",
        releaseDate: "2022-10-01",
        type: "Single",
        imageUrl: null,
        aliases: ["축복"]
    },
    {
        albumId: "album-11",
        artistId: "artist-2",
        artistName: "スピッツ",
        title: "群青",
        releaseDate: "2007-08-01",
        type: "Single",
        imageUrl: null,
        aliases: ["군청"]
    },
    {
        albumId: "album-12",
        artistId: "artist-2",
        artistName: "スピッツ",
        title: "さざなみCD",
        releaseDate: "2007-10-10",
        type: "Album",
        imageUrl: null
    },
    {
        albumId: "album-13",
        artistId: "artist-2",
        artistName: "スピッツ",
        title: "ハチミツ",
        releaseDate: "1995-09-20",
        type: "Album",
        imageUrl: null,
        aliases: ["하치미츠"]
    },
    {
        albumId: "album-14",
        artistId: "artist-3",
        artistName: "米津玄師",
        title: "BOOTLEG",
        releaseDate: "2017-11-01",
        type: "Album",
        imageUrl: null,
        aliases: ["부트레그"]
    },
    {
        albumId: "album-15",
        artistId: "artist-3",
        artistName: "米津玄師",
        title: "STRAY SHEEP",
        releaseDate: "2020-08-05",
        type: "Album",
        imageUrl: null
    },
    {
        albumId: "album-16",
        artistId: "artist-3",
        artistName: "米津玄師",
        title: "Lemon",
        releaseDate: "2018-03-14",
        type: "Single",
        imageUrl: null,
        aliases: ["레몬"]
    },
    {
        albumId: "album-17",
        artistId: "artist-4",
        artistName: "あいみょん",
        title: "瞬間的シックスセンス",
        releaseDate: "2019-02-13",
        type: "Album",
        imageUrl: null
    },
    {
        albumId: "album-18",
        artistId: "artist-4",
        artistName: "あいみょん",
        title: "マリーゴールド",
        releaseDate: "2018-08-08",
        type: "Single",
        imageUrl: null,
        aliases: ["마리골드"]
    },
    {
        albumId: "album-19",
        artistId: "artist-5",
        artistName: "Official髭男dism",
        title: "Traveler",
        releaseDate: "2019-10-09",
        type: "Album",
        imageUrl: null,
        aliases: ["트래블러"]
    },
    {
        albumId: "album-20",
        artistId: "artist-5",
        artistName: "Official髭男dism",
        title: "Pretender",
        releaseDate: "2019-05-15",
        type: "Single",
        imageUrl: null,
        aliases: ["프리텐더"]
    },
    {
        albumId: "album-21",
        artistId: "artist-6",
        artistName: "Ado",
        title: "狂言",
        releaseDate: "2022-01-26",
        type: "Album",
        imageUrl: null,
        aliases: ["광언"]
    },
    {
        albumId: "album-22",
        artistId: "artist-6",
        artistName: "Ado",
        title: "新時代",
        releaseDate: "2022-06-08",
        type: "Single",
        imageUrl: null,
        aliases: ["신시대"]
    },
    {
        albumId: "album-23",
        artistId: "artist-7",
        artistName: "King Gnu",
        title: "CEREMONY",
        releaseDate: "2020-01-15",
        type: "Album",
        imageUrl: null
    },
    {
        albumId: "album-24",
        artistId: "artist-8",
        artistName: "藤井風",
        title: "HELP EVER HURT NEVER",
        releaseDate: "2020-05-20",
        type: "Album",
        imageUrl: null
    },
    {
        albumId: "album-25",
        artistId: "artist-9",
        artistName: "Mrs. GREEN APPLE",
        title: "ANTENNA",
        releaseDate: "2023-07-05",
        type: "Album",
        imageUrl: null
    },
    {
        albumId: "album-26",
        artistId: "artist-10",
        artistName: "Vaundy",
        title: "strobo",
        releaseDate: "2020-05-27",
        type: "Album",
        imageUrl: null
    },
    {
        albumId: "album-27",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "THE BOOK for, (테스트용)",
        releaseDate: "2026-01-01",
        type: "Album",
        imageUrl: null,
        aliases: ["더 북 테스트"]
    }
];


// 곡 테스트 데이터 (duration: 초 단위)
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
    },
    {
        songId: "song-4",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "Epilogue",
        aliases: [],
        releaseDate: "2021-01-06",
        duration: 50,
        imageUrl: null
    },
    {
        songId: "song-5",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "アンコール",
        aliases: ["앙코르"],
        releaseDate: "2021-01-06",
        duration: 271,
        imageUrl: null
    },
    {
        songId: "song-6",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "ハルジオン",
        aliases: ["하루지온"],
        releaseDate: "2020-05-11",
        duration: 198,
        imageUrl: null
    },
    {
        songId: "song-7",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "あの夢をなぞって",
        aliases: ["그 꿈을 덧그리며"],
        releaseDate: "2020-01-18",
        duration: 240,
        imageUrl: null
    },
    {
        songId: "song-8",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "たぶん",
        aliases: ["아마"],
        releaseDate: "2020-07-20",
        duration: 256,
        imageUrl: null
    },
    {
        songId: "song-9",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "ハルカ",
        aliases: ["하루카"],
        releaseDate: "2020-12-18",
        duration: 243,
        imageUrl: null
    },
    {
        songId: "song-10",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "Prologue",
        aliases: [],
        releaseDate: "2021-01-06",
        duration: 35,
        imageUrl: null
    },
    {
        songId: "song-11",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "アイドル",
        aliases: ["아이돌"],
        releaseDate: "2023-04-12",
        duration: 213,
        imageUrl: null
    },
    {
        songId: "song-12",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "勇者",
        aliases: ["용사"],
        releaseDate: "2023-09-29",
        duration: 194,
        imageUrl: null
    },
    {
        songId: "song-13",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "怪物",
        aliases: ["괴물"],
        releaseDate: "2021-01-06",
        duration: 206,
        imageUrl: null
    },
    {
        songId: "song-14",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "祝福",
        aliases: ["축복"],
        releaseDate: "2022-10-01",
        duration: 192,
        imageUrl: null
    },
    {
        songId: "song-15",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "三原色",
        aliases: ["삼원색"],
        releaseDate: "2021-07-02",
        duration: 220,
        imageUrl: null
    },
    {
        songId: "song-16",
        artistId: "artist-2",
        artistName: "スピッツ",
        title: "チェリー",
        aliases: ["체리"],
        releaseDate: "1996-04-10",
        duration: 261,
        imageUrl: null
    },
    {
        songId: "song-17",
        artistId: "artist-2",
        artistName: "スピッツ",
        title: "ロビンソン",
        aliases: ["로빈슨"],
        releaseDate: "1995-04-05",
        duration: 260,
        imageUrl: null
    },
    {
        songId: "song-18",
        artistId: "artist-2",
        artistName: "スピッツ",
        title: "魔法のコトバ",
        aliases: ["마법의 말"],
        releaseDate: "2006-07-12",
        duration: null,
        imageUrl: null
    },
    {
        songId: "song-19",
        artistId: "artist-3",
        artistName: "米津玄師",
        title: "Lemon",
        aliases: ["레몬"],
        releaseDate: "2018-03-14",
        duration: 255,
        imageUrl: null
    },
    {
        songId: "song-20",
        artistId: "artist-3",
        artistName: "米津玄師",
        title: "ピースサイン",
        aliases: ["피스 사인"],
        releaseDate: "2017-06-21",
        duration: 237,
        imageUrl: null
    },
    {
        songId: "song-21",
        artistId: "artist-3",
        artistName: "米津玄師",
        title: "感電",
        aliases: ["감전"],
        releaseDate: "2020-07-06",
        duration: 264,
        imageUrl: null
    },
    {
        songId: "song-22",
        artistId: "artist-4",
        artistName: "あいみょん",
        title: "マリーゴールド",
        aliases: ["마리골드"],
        releaseDate: "2018-08-08",
        duration: 306,
        imageUrl: null
    },
    {
        songId: "song-23",
        artistId: "artist-4",
        artistName: "あいみょん",
        title: "今夜このまま",
        aliases: ["오늘 밤 이대로"],
        releaseDate: "2018-11-14",
        duration: 236,
        imageUrl: null
    },
    {
        songId: "song-24",
        artistId: "artist-5",
        artistName: "Official髭男dism",
        title: "Pretender",
        aliases: ["프리텐더"],
        releaseDate: "2019-05-15",
        duration: 326,
        imageUrl: null
    },
    {
        songId: "song-25",
        artistId: "artist-5",
        artistName: "Official髭男dism",
        title: "宿命",
        aliases: ["숙명"],
        releaseDate: "2019-07-31",
        duration: 280,
        imageUrl: null
    },
    {
        songId: "song-26",
        artistId: "artist-6",
        artistName: "Ado",
        title: "うっせぇわ",
        aliases: ["시끄러워"],
        releaseDate: "2020-10-23",
        duration: 202,
        imageUrl: null
    },
    {
        songId: "song-27",
        artistId: "artist-6",
        artistName: "Ado",
        title: "新時代",
        aliases: ["신시대"],
        releaseDate: "2022-06-08",
        duration: 228,
        imageUrl: null
    },
    {
        songId: "song-28",
        artistId: "artist-7",
        artistName: "King Gnu",
        title: "白日",
        aliases: ["백일"],
        releaseDate: "2019-02-22",
        duration: 280,
        imageUrl: null
    },
    {
        songId: "song-29",
        artistId: "artist-8",
        artistName: "藤井風",
        title: "死ぬのがいいわ",
        aliases: ["죽는 게 나아"],
        releaseDate: "2020-05-20",
        duration: 185,
        imageUrl: null
    },
    {
        songId: "song-30",
        artistId: "artist-9",
        artistName: "Mrs. GREEN APPLE",
        title: "ケセラセラ",
        aliases: ["케세라세라"],
        releaseDate: "2023-04-25",
        duration: null,
        imageUrl: null
    },
    {
        songId: "song-31",
        artistId: "artist-10",
        artistName: "Vaundy",
        title: "怪獣の花唄",
        aliases: ["괴수의 꽃노래"],
        releaseDate: "2020-05-11",
        duration: 224,
        imageUrl: null
    },
    {
        songId: "song-32",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "群青 Live (테스트용)",
        aliases: ["군청 라이브"],
        releaseDate: "2026-01-01",
        duration: null,
        imageUrl: null
    },
    {
        songId: "song-33",
        artistId: "artist-1",
        artistName: "YOASOBI",
        title: "群青 Acoustic (테스트용)",
        aliases: ["군청 어쿠스틱"],
        releaseDate: "2026-01-01",
        duration: null,
        imageUrl: null
    }
];


// 앨범 수록곡 테스트 데이터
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
    },
    {
        albumId: "album-1",
        songId: "song-4",
        trackNumber: 1
    },
    {
        albumId: "album-1",
        songId: "song-5",
        trackNumber: 2
    },
    {
        albumId: "album-1",
        songId: "song-6",
        trackNumber: 3
    },
    {
        albumId: "album-1",
        songId: "song-7",
        trackNumber: 4
    },
    {
        albumId: "album-1",
        songId: "song-8",
        trackNumber: 5
    },
    {
        albumId: "album-1",
        songId: "song-9",
        trackNumber: 7
    },
    {
        albumId: "album-1",
        songId: "song-10",
        trackNumber: 9
    },
    {
        albumId: "album-3",
        songId: "song-11",
        trackNumber: 1
    },
    {
        albumId: "album-4",
        songId: "song-13",
        trackNumber: 1
    },
    {
        albumId: "album-4",
        songId: "song-15",
        trackNumber: 2
    },
    {
        albumId: "album-5",
        songId: "song-11",
        trackNumber: 1
    },
    {
        albumId: "album-5",
        songId: "song-12",
        trackNumber: 2
    },
    {
        albumId: "album-5",
        songId: "song-14",
        trackNumber: 3
    },
    {
        albumId: "album-6",
        songId: "song-2",
        trackNumber: 1
    },
    {
        albumId: "album-7",
        songId: "song-12",
        trackNumber: 1
    },
    {
        albumId: "album-8",
        songId: "song-13",
        trackNumber: 1
    },
    {
        albumId: "album-9",
        songId: "song-6",
        trackNumber: 1
    },
    {
        albumId: "album-10",
        songId: "song-14",
        trackNumber: 1
    },
    {
        albumId: "album-11",
        songId: "song-3",
        trackNumber: 1
    },
    {
        albumId: "album-12",
        songId: "song-3",
        trackNumber: 1
    },
    {
        albumId: "album-12",
        songId: "song-18",
        trackNumber: 2
    },
    {
        albumId: "album-13",
        songId: "song-17",
        trackNumber: 1
    },
    {
        albumId: "album-14",
        songId: "song-20",
        trackNumber: 1
    },
    {
        albumId: "album-15",
        songId: "song-19",
        trackNumber: 1
    },
    {
        albumId: "album-15",
        songId: "song-21",
        trackNumber: 2
    },
    {
        albumId: "album-16",
        songId: "song-19",
        trackNumber: 1
    },
    {
        albumId: "album-17",
        songId: "song-22",
        trackNumber: 1
    },
    {
        albumId: "album-17",
        songId: "song-23",
        trackNumber: 2
    },
    {
        albumId: "album-18",
        songId: "song-22",
        trackNumber: 1
    },
    {
        albumId: "album-19",
        songId: "song-24",
        trackNumber: 1
    },
    {
        albumId: "album-19",
        songId: "song-25",
        trackNumber: 2
    },
    {
        albumId: "album-20",
        songId: "song-24",
        trackNumber: 1
    },
    {
        albumId: "album-21",
        songId: "song-26",
        trackNumber: 1
    },
    {
        albumId: "album-22",
        songId: "song-27",
        trackNumber: 1
    },
    {
        albumId: "album-23",
        songId: "song-28",
        trackNumber: 1
    },
    {
        albumId: "album-24",
        songId: "song-29",
        trackNumber: 1
    },
    {
        albumId: "album-25",
        songId: "song-30",
        trackNumber: 1
    },
    {
        albumId: "album-26",
        songId: "song-31",
        trackNumber: 1
    },
    {
        albumId: "album-27",
        songId: "song-32",
        trackNumber: 1
    },
    {
        albumId: "album-27",
        songId: "song-33",
        trackNumber: 2
    }
];



// SCR-003 공연 화면 검증용 가데이터
export const mockConcerts = [

    // 다가오는 공연
    {
        concertId: "concert-1",
        artistId: "artist-1",
        title: "YOASOBI TEST LIVE 2027",
        concertDate: "2027-04-17T18:00:00",
        venue: "서울",
        imageUrl: null
    },
    {
        concertId: "concert-2",
        artistId: "artist-1",
        title: "YOASOBI TEST TOUR 2027",
        concertDate: "2027-06-20T18:00:00",
        venue: "도쿄",
        imageUrl: null
    },

    // 지난 공연
    {
        concertId: "concert-3",
        artistId: "artist-1",
        title: "YOASOBI TEST LIVE 2026",
        concertDate: "2026-10-15T18:00:00",
        venue: "서울",
        imageUrl: null
    },
    {
        concertId: "concert-4",
        artistId: "artist-1",
        title: "YOASOBI TEST LIVE 2025",
        concertDate: "2025-12-07T18:00:00",
        venue: "오사카",
        imageUrl: null
    }
];


export const mockReviews = [
    // 감상 가데이터
];