import { Link } from "react-router-dom";
import {
    Music,
    Disc3,
    CalendarDays,
    Search,
    ChevronRight
} from "lucide-react";

import { useMyRecordsController } from
    "../../controllers/member/useMyRecordsController";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";


// 기록 유형 필터
const recordTypes = [
    { value: "ALL", label: "전체" },
    { value: "CONCERT", label: "공연 후기" },
    { value: "ALBUM", label: "앨범 감상" },
    { value: "SONG", label: "곡 감상" }
];


// 기록 유형별 표시 정보
const recordTypeInfo = {
    CONCERT: {
        label: "공연 후기",
        icon: CalendarDays
    },
    ALBUM: {
        label: "앨범 감상",
        icon: Disc3
    },
    SONG: {
        label: "곡 감상",
        icon: Music
    }
};


// 개인 기록 카드
function ArchiveRecordCard({ record }) {

    const typeInfo = recordTypeInfo[record.type];

    const RecordIcon = typeInfo?.icon ?? Music;

    const artistNames =
        (record.artistNames ?? []).join(" · ");

    const attendedDates =
        (record.attendedDates ?? []).join(", ");

    const targetInfo = [
        record.targetName,
        artistNames,
        attendedDates
            ? `관람일: ${attendedDates}`
            : null
    ].filter(Boolean).join(" · ");


    return (
        <Link
            to={`/reviews/${record.reviewId}`}
            className="archive-record-card"
        >

            {/* 기록 대상 이미지 */}
            <div className="archive-record-image">

                {record.imageUrl ? (

                    <img
                        src={record.imageUrl}
                        alt={record.targetName ?? ""}
                        loading="lazy"
                    />

                ) : (

                    <RecordIcon size={24} />

                )}

            </div>


            {/* 기록 기본 정보 */}
            <div className="archive-record-info">

                <span className="archive-record-meta">
                    {typeInfo?.label ?? "기록"}
                </span>

                <strong>{record.title}</strong>

                {targetInfo && (
                    <span>{targetInfo}</span>
                )}

            </div>


            {/* 작성일 및 공개 여부 */}
            <div className="archive-record-status">

                <span>
                    {record.createdAt?.slice(0, 10) ?? "-"}
                </span>

                <span>
                    {record.isPublic ? "공개" : "비공개"}
                </span>

            </div>

            <ChevronRight size={16} />

        </Link>
    );
}


// SCR-011 나의 기록 관리 화면
export default function MyRecords() {

    const {
        records,
        totalCount,
        partial,

        loading,
        error,
        retry,

        type,
        changeType,
        keyword,
        setKeyword,
        visibility,
        setVisibility,
        sort,
        setSort,

        handleSearch,
        resetFilters

    } = useMyRecordsController();


    return (
        <section className="my-records-section">

            {/* 기록 유형 필터 */}
            <div className="archive-type-tabs">

                {recordTypes.map(item => (

                    <button
                        key={item.value}
                        type="button"
                        className={
                            type === item.value
                                ? "active"
                                : ""
                        }
                        aria-pressed={type === item.value}
                        onClick={() =>
                            changeType(item.value)
                        }
                    >
                        {item.label}
                    </button>

                ))}

            </div>


            {/* 검색 및 필터 영역 */}
            <div className="archive-toolbar">

                {/* 기록 검색 */}
                <form
                    className="archive-search"
                    onSubmit={handleSearch}
                >

                    <Search size={16} />

                    <input
                        type="search"
                        aria-label="기록 검색"
                        placeholder="아티스트, 공연, 앨범, 곡 검색"
                        value={keyword}
                        maxLength={200}
                        onChange={event =>
                            setKeyword(event.target.value)
                        }
                    />

                    <button type="submit">
                        검색
                    </button>

                </form>


                {/* 공개 여부 및 정렬 */}
                <div className="archive-filters">

                    <select
                        aria-label="공개 여부"
                        value={visibility}
                        onChange={event =>
                            setVisibility(event.target.value)
                        }
                    >
                        <option value="ALL">
                            공개 여부: 전체
                        </option>

                        <option value="PUBLIC">
                            공개
                        </option>

                        <option value="PRIVATE">
                            비공개
                        </option>
                    </select>


                    <select
                        aria-label="기록 정렬"
                        value={sort}
                        onChange={event =>
                            setSort(event.target.value)
                        }
                    >
                        <option value="LATEST">
                            최근 작성순
                        </option>

                        <option value="OLDEST">
                            오래된 작성순
                        </option>

                        {type === "CONCERT" && (
                            <>
                                <option value="ATTENDED_LATEST">
                                    최근 관람일순
                                </option>

                                <option value="ATTENDED_OLDEST">
                                    오래된 관람일순
                                </option>
                            </>
                        )}

                    </select>


                    <button
                        type="button"
                        onClick={resetFilters}
                    >
                        초기화
                    </button>

                </div>

            </div>


            {/* 기록 목록 */}
            {loading ? (

                <Loading />

            ) : error ? (

                <ErrorMessage
                    message={error}
                    onRetry={retry}
                />

            ) : (

                <>
                    <div className="archive-result-count">
                        총 {totalCount}건
                    </div>


                    {partial && (
                        <p className="archive-notice">
                            일부 기록 정보를 불러올 수 없습니다.
                        </p>
                    )}


                    {records.length === 0 ? (

                        <EmptyState
                            message="조회된 기록이 없습니다."
                        />

                    ) : (

                        <div className="archive-record-list">

                            {records.map(record => (

                                <ArchiveRecordCard
                                    key={record.reviewId}
                                    record={record}
                                />

                            ))}

                        </div>

                    )}
                </>
            )}

        </section>
    );
}