import { Link } from "react-router-dom";

import {
    BookOpen,
    Music,
    Disc3,
    CalendarDays,
    Globe,
    Lock,
    Search,
    RotateCcw,
    ChevronRight,
} from "lucide-react";

import { useArchiveController } from
    "../../controllers/archive/useArchiveController";

import {
    ARCHIVE_TYPES,
    getArchiveTypeLabel,
} from "../../models/archive/archiveModel";

import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";


// SCR-011 나의 기록 관리
export default function MyRecords() {

    const {
        stats,
        statsLoading,
        statsError,
        retryStats,

        records,
        totalCount,
        recordsPartial,
        recordsLoading,
        recordsError,
        retryRecords,

        filter,
        updateFilter,
        applyFilter,
        resetFilter,

    } = useArchiveController();


    const isConcert =
        filter.type === ARCHIVE_TYPES.CONCERT;


    return (
        <div className="archive">

            {/* 1. 개인 활동 통계 */}
            <section className="archive-section">

                <h2>나의 활동</h2>

                {statsLoading ? (

                    <Loading message="활동 통계를 조회 중입니다." />

                ) : statsError ? (

                    <ErrorMessage
                        message={statsError}
                        onRetry={retryStats}
                    />

                ) : stats && (

                    <>

                        <div className="archive-stats-grid">

                            <div className="archive-stat">
                                <span>관심 아티스트</span>
                                <strong>{stats.favoriteCount ?? "-"}</strong>
                            </div>

                            <div className="archive-stat">
                                <span>전체 기록</span>
                                <strong>{stats.recordCount ?? "-"}</strong>
                            </div>

                            <div className="archive-stat">
                                <span>예정 공연</span>
                                <strong>{stats.upcomingCount ?? "-"}</strong>
                            </div>

                            <div className="archive-stat">
                                <span>관람 공연</span>
                                <strong>{stats.attendedCount ?? "-"}</strong>
                            </div>

                        </div>

                        {stats.partial && (
                            <p className="archive-notice">
                                일부 활동 통계를 조회하지 못했습니다.
                            </p>
                        )}

                    </>

                )}

            </section>


            {/* 2. 기록 검색 및 필터 */}
            <section className="archive-section">

                <h2>나의 기록</h2>

                <form
                    className="archive-filter"
                    onSubmit={(event) => {

                        event.preventDefault();
                        applyFilter();

                    }}
                >

                    {/* 기록 유형 */}
                    <div className="archive-type-tabs">

                        {Object.values(ARCHIVE_TYPES).map((type) => (

                            <button
                                key={type}
                                type="button"
                                className={
                                    `archive-type-button ${
                                        filter.type === type
                                            ? "active"
                                            : ""
                                    }`
                                }
                                onClick={() =>
                                    updateFilter("type", type)
                                }
                            >
                                {getArchiveTypeLabel(type)}
                            </button>

                        ))}

                    </div>


                    <div className="archive-filter-row">

                        {/* 검색어 */}
                        <input
                            type="search"
                            className="archive-search-input"
                            aria-label="기록 검색"
                            placeholder="제목, 아티스트 등으로 검색"
                            value={filter.keyword}
                            onChange={(event) =>
                                updateFilter(
                                    "keyword",
                                    event.target.value
                                )
                            }
                        />


                        {/* 공개 여부 */}
                        <select
                            aria-label="공개 여부"
                            value={filter.isPublic}
                            onChange={(event) =>
                                updateFilter(
                                    "isPublic",
                                    event.target.value
                                )
                            }
                        >

                            <option value="">
                                전체 공개 상태
                            </option>

                            <option value="true">
                                공개
                            </option>

                            <option value="false">
                                비공개
                            </option>

                        </select>


                        {/* 정렬 */}
                        <select
                            aria-label="기록 정렬"
                            value={filter.sort}
                            onChange={(event) =>
                                updateFilter(
                                    "sort",
                                    event.target.value
                                )
                            }
                        >

                            <option value="LATEST">
                                작성일 최신순
                            </option>

                            <option value="OLDEST">
                                작성일 오래된순
                            </option>

                            {isConcert && (

                                <>

                                    <option value="ATTENDED_LATEST">
                                        관람일 최신순
                                    </option>

                                    <option value="ATTENDED_OLDEST">
                                        관람일 오래된순
                                    </option>

                                </>

                            )}

                        </select>

                    </div>


                    {/* 공연 관람일 검색 */}
                    {isConcert && (

                        <div className="archive-date-filter">

                            <CalendarDays size={18} />

                            <span>관람일</span>

                            <input
                                type="date"
                                aria-label="관람 시작 날짜"
                                value={filter.fromDate}
                                onChange={(event) =>
                                    updateFilter(
                                        "fromDate",
                                        event.target.value
                                    )
                                }
                            />

                            <span>~</span>

                            <input
                                type="date"
                                aria-label="관람 종료 날짜"
                                value={filter.toDate}
                                min={filter.fromDate || undefined}
                                onChange={(event) =>
                                    updateFilter(
                                        "toDate",
                                        event.target.value
                                    )
                                }
                            />

                        </div>

                    )}


                    {/* 검색 및 초기화 */}
                    <div className="archive-filter-actions">

                        <button
                            type="button"
                            className="archive-reset-button"
                            onClick={resetFilter}
                        >
                            <RotateCcw size={16} />
                            초기화
                        </button>

                        <button
                            type="submit"
                            className="archive-search-button"
                        >
                            <Search size={16} />
                            검색
                        </button>

                    </div>

                </form>


                {/* 3. 개인 기록 목록 */}
                <div className="archive-list-heading">

                    <span>총 {totalCount}개의 기록</span>

                </div>

                {recordsPartial && (
                    <p className="archive-notice">
                        일부 기록 정보를 조회하지 못했습니다.
                    </p>
                )}

                {recordsLoading ? (

                    <Loading message="기록을 조회 중입니다." />

                ) : recordsError ? (

                    <ErrorMessage
                        message={recordsError}
                        onRetry={retryRecords}
                    />

                ) : records.length === 0 ? (

                    <EmptyState
                        message="조건에 맞는 기록이 없습니다."
                    />

                ) : (

                    <div className="archive-record-list">

                        {records.map((record) => (

                            <ArchiveRecordCard
                                key={record.reviewId}
                                record={record}
                            />

                        ))}

                    </div>

                )}

            </section>

        </div>
    );
}


// 개인 기록 카드
function ArchiveRecordCard({ record }) {

    const isConcert =
        record.type === ARCHIVE_TYPES.CONCERT;

    const isAlbum =
        record.type === ARCHIVE_TYPES.ALBUM;

    const isSong =
        record.type === ARCHIVE_TYPES.SONG;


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
                        alt={record.targetName || record.title}
                        loading="lazy"
                    />

                ) : (

                    <>

                        {isConcert && <CalendarDays size={28} />}

                        {isAlbum && <Disc3 size={28} />}

                        {isSong && <Music size={28} />}

                        {!isConcert && !isAlbum && !isSong && (
                            <BookOpen size={28} />
                        )}

                    </>

                )}

            </div>


            {/* 기록 정보 */}
            <div className="archive-record-info">

                <div className="archive-record-meta">

                    <span className="archive-record-type">
                        {getArchiveTypeLabel(record.type)}
                    </span>

                    <span className="archive-record-visibility">

                        {record.isPublic
                            ? <Globe size={13} />
                            : <Lock size={13} />}

                        {record.isPublic
                            ? "공개"
                            : "비공개"}

                    </span>

                </div>


                <strong className="archive-record-title">
                    {record.title}
                </strong>


                {record.targetName && (
                    <span className="archive-record-target">
                        {record.targetName}
                    </span>
                )}


                {record.artistNames?.length > 0 && (
                    <span className="archive-record-artist">
                        {record.artistNames.join(", ")}
                    </span>
                )}


                {/* 공연 관람 날짜 */}
                {isConcert &&
                    record.attendedDates?.length > 0 && (

                    <span className="archive-record-date">

                        관람일: {record.attendedDates.join(", ")}

                    </span>

                )}


                <span className="archive-record-date">

                    작성일: {record.createdAt
                        ?.replace("T", " ")
                        .slice(0, 16) || "-"}

                </span>

            </div>

            <ChevronRight
                className="archive-record-arrow"
                size={20}
            />

        </Link>
    );
}