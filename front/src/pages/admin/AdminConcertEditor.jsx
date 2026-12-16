
import {
    useState,
    useEffect,
    useRef
} from "react";

import {
    useParams,
    useNavigate
} from "react-router-dom";

import {
    useAdminConcertEditorController
} from "../../controllers/admin/useAdminConcertEditorController";

import {
    concertStatusLabels,
    searchAdminArtists,
    newArtist,
    newSession,
    newTicket,
    newPrice,
    toConcertCard,
    isLinked
} from "../../models/admin/adminConcertsModel";

import ConcertCard from "../../components/music/ConcertCard";
import TicketCard from "../../components/concert/TicketCard";
import Loading from "../../components/Loading";
import ErrorMessage from "../../components/ErrorMessage";
import EmptyState from "../../components/EmptyState";

import "../concert/Concert.css";
import "./AdminPage.css";


// ========================================
// 1. 공통 입력 컴포넌트
// ========================================

function Field({
    label,
    value,
    onChange,
    type = "text",
    required = false
}) {

    return (

        <label className="admin-field">

            <span>{label}</span>

            <input
                type={type}
                value={value ?? ""}
                required={required}
                step={
                    type === "number"
                        ? "any"
                        : type === "time" ||
                          type === "datetime-local"
                            ? 1
                            : undefined
                }
                min={
                    type === "number"
                        ? 0
                        : undefined
                }
                onChange={event =>
                    onChange(event.target.value)
                }
            />

        </label>
    );
}


function SelectField({
    label,
    value,
    options,
    onChange
}) {

    return (

        <label className="admin-field">

            <span>{label}</span>

            <select
                value={value ?? ""}
                onChange={event =>
                    onChange(event.target.value)
                }
            >

                {Object.entries(options).map(
                    ([key, text]) => (

                        <option
                            key={key}
                            value={key}
                        >
                            {text}
                        </option>

                    )
                )}

            </select>

        </label>
    );
}


// ========================================
// 2. 입력 항목 정의
// ========================================

const concertFields = [

    ["공연명", "title", "text"],
    ["부제", "subtitle", "text"],
    ["투어명", "tourName", "text"],
    ["시작일", "startDate", "date"],
    ["종료일", "endDate", "date"],
    ["공연장", "venue", "text"],
    ["개최 지역", "region", "text"],
    ["공연장 주소", "address", "text"],
    ["주최사", "organizer", "text"],
    ["대표 이미지 URL", "imageUrl", "url"]

];

const editableConcertFields = [

    "title",
    "startDate",
    "endDate",
    "venue",
    "imageUrl"

];

const sessionFields = [

    ["공연 날짜", "concertDate", "date"],
    ["시작 시간", "startTime", "time"],
    ["종료 일시", "endTime", "datetime-local"],
    ["공연장", "venue", "text"],
    ["개최 지역", "region", "text"]

];

const ticketFields = [

    ["예매처", "platform", "text"],
    ["예매 시작 일시", "startDate", "datetime-local"],
    ["예매 종료 일시", "endDate", "datetime-local"],
    ["예매 조건", "conditions", "text"],
    ["예매 링크", "bookingUrl", "url"]

];

const priceFields = [

    ["좌석 등급", "seatType", "text"],
    ["가격", "price", "number"],
    ["통화", "currency", "text"]

];

const ticketTypeLabels = {

    "": "미확인",
    PRESALE: "선예매",
    GENERAL: "일반예매",
    OTHER: "기타"

};

const ticketStatusLabels = {

    UPCOMING: "예정",
    ONGOING: "진행 중",
    ENDED: "종료",
    CANCELED: "취소",
    UNKNOWN: "미확인"

};


// ========================================
// 3. 실제 아티스트 검색 및 연계
// ========================================

function ArtistEditor({
    artist,
    onChange,
    onRemove
}) {

    const [keyword, setKeyword] =
        useState("");

    const [results, setResults] =
        useState([]);

    const [loading, setLoading] =
        useState(false);

    const [searched, setSearched] =
        useState(false);

    const [error, setError] =
        useState("");

    const requestRef = useRef(null);


    useEffect(() => {

        return () => {

            requestRef.current?.abort();
        };

    }, []);


    // 검색어 변경 시 이전 결과 무효화
    function changeKeyword(value) {

        requestRef.current?.abort();

        setKeyword(value);

        setResults([]);

        setError("");

        setSearched(false);

        setLoading(false);
    }


    // 검색 버튼 또는 Enter로만 실제 호출
    async function search() {

        if (
            !keyword.trim() ||
            loading
        ) {
            return;
        }

        requestRef.current?.abort();

        const request =
            new AbortController();

        requestRef.current = request;

        setLoading(true);

        setSearched(false);

        setError("");

        setResults([]);


        try {

            const items =
                await searchAdminArtists(
                    keyword,
                    request.signal
                );

            if (request.signal.aborted) {
                return;
            }

            setResults(items);

            setSearched(true);

        } catch (err) {

            if (request.signal.aborted) {
                return;
            }

            setError(

                err.response?.data?.message ||

                "아티스트 검색에 실패했습니다."

            );

        } finally {

            if (!request.signal.aborted) {

                setLoading(false);
            }
        }
    }


    // 기존 연결된 아티스트 유지
    const options = {

        "": "미연계",

        ...(artist.artistId

            ? {
                [artist.artistId]:
                    artist.name || artist.artistId
            }

            : {}),

        ...Object.fromEntries(

            results.map(item => [

                item.artistId,

                `${item.name} (${item.artistId})`

            ])
        )
    };


    function selectArtist(artistId) {

        if (!artistId) {

            onChange({
                ...artist,
                artistId: null,
                linkStatus: "UNLINKED"
            });

            return;
        }

        const selected = results.find(
            item => item.artistId === artistId
        );

        onChange({

            ...artist,

            // 원문 명칭이 있으면 보존
            name:
                artist.name?.trim()
                    ? artist.name
                    : selected?.name ?? "",

            artistId,

            linkStatus: "LINKED"

        });
    }


    return (

        <div className="admin-repeat-item">

            <div className="admin-form-grid">

                <Field
                    label="아티스트 원문 명칭"
                    value={artist.name}
                    required
                    onChange={name =>

                        // 명칭 변경 시 기존 연결 해제
                        onChange({
                            ...artist,
                            name,
                            artistId: null,
                            linkStatus: "UNLINKED"
                        })
                    }
                />


                <label className="admin-field">

                    <span>아티스트 검색</span>

                    <input
                        type="text"
                        value={keyword}
                        onChange={event =>
                            changeKeyword(
                                event.target.value
                            )
                        }
                        onKeyDown={event => {

                            if (event.key === "Enter") {

                                event.preventDefault();

                                search();
                            }
                        }}
                    />

                </label>


                <SelectField
                    label="아티스트 연결"
                    value={artist.artistId}
                    options={options}
                    onChange={selectArtist}
                />

            </div>


            <div className="admin-form-actions">

                <button
                    type="button"
                    className="admin-button"
                    disabled={
                        loading ||
                        !keyword.trim()
                    }
                    onClick={search}
                >

                    {loading
                        ? "검색 중..."
                        : "검색"}

                </button>

            </div>


            {loading && (

                <Loading
                    message="아티스트를 검색하고 있습니다."
                />

            )}


            {error && (

                <ErrorMessage
                    message={error}
                    onRetry={search}
                />

            )}


            {searched && results.length === 0 && (

                <EmptyState
                    message="검색 결과가 없습니다."
                />

            )}


            {results.length > 0 && (

                <div className="admin-form-grid">

                    {results.map(item => (

                        <button
                            type="button"
                            className="admin-button"
                            key={item.artistId}
                            aria-pressed={
                                artist.artistId ===
                                item.artistId
                            }
                            onClick={() =>
                                selectArtist(item.artistId)
                            }
                        >

                            {item.imageUrl && (

                                <img
                                    src={item.imageUrl}
                                    alt=""
                                    width={32}
                                    height={32}
                                />

                            )}

                            <span>{item.name}</span>

                            <small>
                                {" "}
                                {item.artistId}
                            </small>

                        </button>

                    ))}

                </div>

            )}


            <div className="admin-form-actions">

                <button
                    type="button"
                    className="admin-button admin-button-danger"
                    onClick={onRemove}
                >
                    입력 행 제거
                </button>

            </div>

        </div>
    );
}


// ========================================
// 4. 공연 상세 관리자 화면
// ========================================

export default function AdminConcertEditor({

    mode = "edit"

}) {

    const { concertId } = useParams();

    const navigate = useNavigate();

    const creating = mode === "create";


    const {

        data,
        draft,
        setDraft,

        loading,
        error,

        saving,
        saveError,
        saveBlocked,
        notice,

        load,
        startEdit,
        cancelEdit,
        reloadAfterConflict,
        save

    } = useAdminConcertEditorController(
        mode,
        concertId
    );


    // ========================================
    // 5. 공연 정보 변경
    // ========================================

    function updateConcert(field, value) {

        setDraft(previous => ({

            ...previous,

            concert: {

                ...previous.concert,

                [field]: value

            }

        }));
    }


    function updateArtists(artists) {

        updateConcert("artists", artists);
    }


    function updateArtist(key, value) {

        setDraft(previous => ({

            ...previous,

            concert: {

                ...previous.concert,

                artists: previous.concert.artists.map(
                    artist =>
                        artist.key === key
                            ? value
                            : artist
                )

            }

        }));
    }


    function updateList(field, items) {

        setDraft(previous => ({

            ...previous,

            [field]: items

        }));
    }


    function updateSession(index, field, value) {

        setDraft(previous => ({

            ...previous,

            sessions: previous.sessions.map(
                (item, i) =>

                    i === index

                        ? {
                            ...item,
                            [field]: value
                        }

                        : item
            )

        }));
    }


    function updateTicket(index, field, value) {

        setDraft(previous => ({

            ...previous,

            tickets: previous.tickets.map(
                (item, i) =>

                    i === index

                        ? {
                            ...item,
                            [field]: value
                        }

                        : item
            )

        }));
    }


    // ========================================
    // 6. 회차 제거
    // ========================================

    function removeSession(sessionId) {

        // 연결된 예매 정보 확인
        if (

            draft.tickets.some(item =>

                String(item.sessionId) ===
                String(sessionId)

            )

        ) {

            window.alert(
                "연결된 예매 정보를 먼저 수정해주세요."
            );

            return;
        }


        const session = draft.sessions.find(
            item => item.sessionId === sessionId
        );

        if (session?.hasReview === true) {

            window.alert(
                "후기가 연결된 회차는 제거할 수 없습니다."
            );

            return;
        }


        updateList(

            "sessions",

            draft.sessions.filter(item =>
                item.sessionId !== sessionId
            )

        );

        // 다른 회원의 후기 및 세트리스트 참조는
        // 서버에서 최종 삭제 가능 여부 검증
    }


    // ========================================
    // 7. 저장 및 취소
    // ========================================

    async function handleSubmit(event) {

        const savedId = await save(event);

        if (creating && savedId != null) {

            navigate(
                `/admin/concerts/${savedId}/edit`,
                { replace: true }
            );
        }
    }


    function handleCancel() {

        if (creating) {

            navigate("/admin/concerts");

        } else {

            cancelEdit();
        }
    }


    // ========================================
    // 8. 조회 상태
    // ========================================

    if (loading) {

        return <Loading />;
    }


    if (error) {

        return (

            <div className="admin-management">

                {notice && (
                    <p role="status">{notice}</p>
                )}

                <ErrorMessage
                    message={error}
                    onRetry={load}
                />

                <button
                    type="button"
                    className="admin-button"
                    onClick={() =>
                        navigate("/admin/concerts")
                    }
                >
                    목록으로
                </button>

            </div>
        );
    }


    if (!data && !draft) {

        return (

            <EmptyState
                message="공연 정보가 없습니다."
            />

        );
    }


    const concert =
        draft?.concert ?? data?.concert;


    // ========================================
    // 9. 화면 구성
    // ========================================

    return (

        <div className="admin-management concert-detail-page admin-concert-editor">

            <div className="admin-page-header">

                <h1>

                    {creating
                        ? "공연 등록"
                        : "공연 상세 관리"}

                </h1>

                <button
                    type="button"
                    className="admin-button"
                    disabled={saving}
                    onClick={() =>
                        navigate("/admin/concerts")
                    }
                >
                    목록으로
                </button>

            </div>


            {notice && (

                <p role="status">{notice}</p>

            )}


            {/* ========================================
                10. 공연 상세 조회 모드
            ======================================== */}

            {!draft && data && (

                <>

                    <div className="admin-form-actions">

                        <button
                            type="button"
                            className="admin-button admin-button-primary"
                            onClick={startEdit}
                            disabled={saveBlocked || saving}
                        >
                            정보 수정
                        </button>

                    </div>


                    <ConcertCard

                        concert={toConcertCard(data)}

                        detail={true}

                    />


                    {/* 예매 정보 */}

                    <section className="concert-ticket-section">

                        <h3>예매 정보</h3>

                        <div className="ticket-table-wrapper">

                            <table className="ticket-table">

                                <thead>

                                    <tr>
                                        <th>예매 유형</th>
                                        <th>예매 일시</th>
                                        <th>예매처</th>
                                        <th>상태</th>
                                    </tr>

                                </thead>

                                <tbody>

                                    {data.tickets.length === 0 ? (

                                        <tr>

                                            <td colSpan={4}>

                                                <EmptyState
                                                    message="등록된 예매 정보가 없습니다."
                                                />

                                            </td>

                                        </tr>

                                    ) : (

                                        data.tickets.map(ticket => (

                                            <TicketCard
                                                key={ticket.ticketId}
                                                ticket={ticket}
                                            />

                                        ))
                                    )}

                                </tbody>

                            </table>

                        </div>

                    </section>


                    {/* 세트리스트 연동 예정 */}

                    <section className="setlist-section">

                        <h3>세트리스트</h3>

                        <EmptyState
                            message="회차별 세트리스트 API 연동 예정입니다."
                        />

                    </section>


                    {/* 공개 후기 연동 예정 */}

                    <section className="concert-review-section">

                        <h3>공연 후기</h3>

                        <EmptyState
                            message="공개 후기 API 연동 예정입니다."
                        />

                    </section>


                    {/* 관리자 설정 */}

                    <section className="admin-panel admin-concert-settings">

                        <h2>관리자 설정</h2>

                        <p>

                            아티스트 연계 상태:{" "}

                            {isLinked(concert)
                                ? "연계 완료"
                                : "미연계"}

                        </p>

                        <p>

                            정보 출처:{" "}

                            {concert.source || "미확인"}

                        </p>

                        <p>

                            자동 갱신:{" "}

                            {concert.autoUpdate
                                ? "허용"
                                : "수정 정보 보호"}

                        </p>

                    </section>

                </>

            )}


            {/* ========================================
                11. 공연 등록 및 수정 모드
            ======================================== */}

            {draft && (

                <form
                    className="admin-concert-form"
                    onSubmit={handleSubmit}
                >

                    <fieldset
                        disabled={saving}
                        className="admin-editor-fieldset"
                    >


                        {/* 공연 기본 정보 */}

                        <div className="concert-detail-card">

                            <div className="concert-card-image">

                                {concert.imageUrl && (

                                    <img
                                        src={concert.imageUrl}
                                        alt="공연 포스터"
                                    />

                                )}

                            </div>


                            <div className="concert-detail-info">

                                <div className="admin-form-grid">

                                    {concertFields

                                        .filter(([, field]) =>

                                            creating ||

                                            editableConcertFields
                                                .includes(field)

                                        )

                                        .map(([label, field, type]) => (

                                            <Field
                                                key={field}
                                                label={label}
                                                type={type}
                                                required={field === "title"}
                                                value={concert[field]}
                                                onChange={value =>
                                                    updateConcert(
                                                        field,
                                                        value
                                                    )
                                                }
                                            />

                                        ))}


                                    <SelectField
                                        label="공연 상태"
                                        value={concert.status}
                                        options={concertStatusLabels}
                                        onChange={value =>
                                            updateConcert(
                                                "status",
                                                value
                                            )
                                        }
                                    />

                                </div>

                            </div>

                        </div>


                        {/* ========================================
                            12. 출연 아티스트
                        ======================================== */}

                        <section className="admin-panel">

                            <div className="admin-panel-header">

                                <h2>출연 아티스트</h2>

                                <button
                                    type="button"
                                    className="admin-button"
                                    onClick={() =>
                                        updateArtists([
                                            ...concert.artists,
                                            newArtist()
                                        ])
                                    }
                                >
                                    + 추가
                                </button>

                            </div>


                            {concert.artists.map(artist => (

                                <ArtistEditor

                                    key={artist.key}

                                    artist={artist}

                                    onChange={value =>
                                        updateArtist(
                                            artist.key,
                                            value
                                        )
                                    }

                                    onRemove={() =>
                                        updateArtists(

                                            concert.artists.filter(
                                                item =>
                                                    item.key !==
                                                    artist.key
                                            )

                                        )
                                    }

                                />

                            ))}


                            {concert.artists.length === 0 && (

                                <EmptyState
                                    message="등록된 아티스트가 없습니다."
                                />

                            )}

                        </section>


                        {/* ========================================
                            13. 공연 회차
                        ======================================== */}

                        <section className="admin-panel">

                            <div className="admin-panel-header">

                                <h2>공연 회차</h2>

                                <button
                                    type="button"
                                    className="admin-button"
                                    onClick={() =>
                                        updateList(
                                            "sessions",
                                            [
                                                ...draft.sessions,
                                                newSession()
                                            ]
                                        )
                                    }
                                >
                                    + 추가
                                </button>

                            </div>


                            {draft.sessions.map(
                                (session, index) => (

                                    <div
                                        key={session.sessionId}
                                        className="admin-repeat-item"
                                    >

                                        <h3>{index + 1}회차</h3>

                                        <div className="admin-form-grid">

                                            {sessionFields

                                                .filter(([, field]) =>

                                                    creating ||

                                                    field !== "region"

                                                )

                                                .map(
                                                    ([label, field, type]) => (

                                                        <Field
                                                            key={field}
                                                            label={label}
                                                            type={type}
                                                            required={
                                                                field === "concertDate"
                                                            }
                                                            value={session[field]}
                                                            onChange={value =>
                                                                updateSession(
                                                                    index,
                                                                    field,
                                                                    value
                                                                )
                                                            }
                                                        />

                                                    )
                                                )}


                                            <SelectField
                                                label="회차 상태"
                                                value={session.status}
                                                options={concertStatusLabels}
                                                onChange={value =>
                                                    updateSession(
                                                        index,
                                                        "status",
                                                        value
                                                    )
                                                }
                                            />

                                        </div>


                                        <div className="admin-form-actions">

                                            <button
                                                type="button"
                                                className="admin-button admin-button-danger"
                                                onClick={() =>
                                                    removeSession(
                                                        session.sessionId
                                                    )
                                                }
                                            >
                                                입력 행 제거
                                            </button>

                                        </div>

                                    </div>

                                )
                            )}


                            {draft.sessions.length === 0 && (

                                <EmptyState
                                    message="확인된 공연 회차가 없습니다."
                                />

                            )}

                        </section>


                        {/* ========================================
                            14. 예매 정보
                        ======================================== */}

                        <section className="admin-panel">

                            <div className="admin-panel-header">

                                <h2>예매 정보</h2>

                                <button
                                    type="button"
                                    className="admin-button"
                                    onClick={() =>
                                        updateList(
                                            "tickets",
                                            [
                                                ...draft.tickets,
                                                newTicket()
                                            ]
                                        )
                                    }
                                >
                                    + 추가
                                </button>

                            </div>


                            {draft.tickets.map((ticket, index) => (

                                <div
                                    key={ticket.ticketId}
                                    className="admin-repeat-item"
                                >

                                    <h3>
                                        예매 정보 {index + 1}
                                    </h3>


                                    <div className="admin-form-grid">

                                        <SelectField
                                            label="예매 유형"
                                            value={ticket.type}
                                            options={ticketTypeLabels}
                                            onChange={value =>
                                                updateTicket(
                                                    index,
                                                    "type",
                                                    value
                                                )
                                            }
                                        />


                                        {ticketFields

                                            .filter(([, field]) =>

                                                creating ||

                                                field !== "conditions"

                                            )

                                            .map(
                                                ([label, field, type]) => (

                                                    <Field
                                                        key={field}
                                                        label={label}
                                                        type={type}
                                                        value={ticket[field]}
                                                        onChange={value =>
                                                            updateTicket(
                                                                index,
                                                                field,
                                                                value
                                                            )
                                                        }
                                                    />

                                                )
                                            )}


                                        <SelectField
                                            label="예매 상태"
                                            value={ticket.status}
                                            options={ticketStatusLabels}
                                            onChange={value =>
                                                updateTicket(
                                                    index,
                                                    "status",
                                                    value
                                                )
                                            }
                                        />


                                        {/* 예매 관련 회차 */}

                                        <label className="admin-field">

                                            <span>관련 공연 회차</span>

                                            <select

                                                value={ticket.sessionId ?? ""}

                                                onChange={event => {

                                                    const session =
                                                        draft.sessions.find(
                                                            item =>
                                                                String(
                                                                    item.sessionId
                                                                ) ===
                                                                event.target.value
                                                        );

                                                    updateTicket(
                                                        index,
                                                        "sessionId",
                                                        session?.sessionId ?? ""
                                                    );
                                                }}

                                            >

                                                <option value="">
                                                    공연 전체 예매
                                                </option>

                                                {draft.sessions.map(
                                                    (session, i) => (

                                                        <option
                                                            key={session.sessionId}
                                                            value={session.sessionId}
                                                        >

                                                            {i + 1}회차 ·{" "}

                                                            {session.concertDate ||
                                                                "날짜 미확인"}

                                                            {" "}

                                                            {session.startTime ||
                                                                ""}

                                                        </option>

                                                    )
                                                )}

                                            </select>

                                        </label>

                                    </div>


                                    {/* ========================================
                                        15. 좌석별 가격
                                    ======================================== */}

                                    <div className="admin-panel-header">

                                        <h3>좌석별 가격</h3>

                                        <button
                                            type="button"
                                            className="admin-button"
                                            onClick={() =>
                                                updateTicket(
                                                    index,
                                                    "prices",
                                                    [
                                                        ...ticket.prices,
                                                        newPrice()
                                                    ]
                                                )
                                            }
                                        >
                                            + 가격 추가
                                        </button>

                                    </div>


                                    {ticket.prices.map(
                                        (price, priceIndex) => (

                                            <div
                                                key={price.key}
                                                className="admin-repeat-item"
                                            >

                                                <div className="admin-form-grid">

                                                    {priceFields.map(
                                                        ([label, field, type]) => (

                                                            <Field

                                                                key={field}

                                                                label={label}

                                                                type={type}

                                                                required

                                                                value={price[field]}

                                                                onChange={value =>

                                                                    updateTicket(

                                                                        index,

                                                                        "prices",

                                                                        ticket.prices.map(
                                                                            (item, i) =>

                                                                                i === priceIndex

                                                                                    ? {
                                                                                        ...item,
                                                                                        [field]: value
                                                                                    }

                                                                                    : item
                                                                        )

                                                                    )
                                                                }

                                                            />

                                                        )
                                                    )}

                                                </div>


                                                <div className="admin-form-actions">

                                                    <button
                                                        type="button"
                                                        className="admin-button admin-button-danger"
                                                        onClick={() =>
                                                            updateTicket(
                                                                index,
                                                                "prices",
                                                                ticket.prices.filter(
                                                                    (_, i) =>
                                                                        i !== priceIndex
                                                                )
                                                            )
                                                        }
                                                    >
                                                        가격 제거
                                                    </button>

                                                </div>

                                            </div>

                                        )
                                    )}


                                    <div className="admin-form-actions">

                                        <button
                                            type="button"
                                            className="admin-button admin-button-danger"
                                            onClick={() =>
                                                updateList(
                                                    "tickets",
                                                    draft.tickets.filter(
                                                        (_, i) => i !== index
                                                    )
                                                )
                                            }
                                        >
                                            예매 입력 행 제거
                                        </button>

                                    </div>

                                </div>

                            ))}


                            {draft.tickets.length === 0 && (

                                <EmptyState
                                    message="등록된 예매 정보가 없습니다."
                                />

                            )}

                        </section>


                        {/* ========================================
                            16. 출처 및 자동 갱신 설정
                        ======================================== */}

                        <section className="admin-panel">

                            <h2>

                                {creating
                                    ? "출처 및 자동 갱신"
                                    : "자동 갱신 설정"}

                            </h2>


                            {creating && (

                                <div className="admin-form-grid">

                                    <Field
                                        label="정보 출처"
                                        value={concert.source}
                                        onChange={value =>
                                            updateConcert(
                                                "source",
                                                value
                                            )
                                        }
                                    />


                                    <Field
                                        label="원본 페이지 URL"
                                        type="url"
                                        value={concert.sourceUrl}
                                        onChange={value =>
                                            updateConcert(
                                                "sourceUrl",
                                                value
                                            )
                                        }
                                    />

                                </div>

                            )}


                            <label className="admin-auto-update">

                                <input
                                    type="checkbox"
                                    checked={concert.autoUpdate}
                                    onChange={event =>
                                        updateConcert(
                                            "autoUpdate",
                                            event.target.checked
                                        )
                                    }
                                />

                                자동 갱신 허용

                            </label>


                            <p className="admin-help-text">

                                자동 갱신을 해제하면 관리자가
                                직접 수정한 정보를 보호합니다.

                            </p>

                            <p className="admin-help-text">

                                자동 갱신을 허용하면 기존 공연,
                                회차 및 예매 정보의 모든 수정 보호가
                                해제됩니다.

                            </p>

                        </section>

                    </fieldset>


                    {/* ========================================
                        17. 저장 오류 및 충돌 처리
                    ======================================== */}

                    {saveError && (

                        <p
                            className="admin-status-danger"
                            role="alert"
                        >
                            {saveError}
                        </p>

                    )}


                    {saveBlocked && (

                        <div className="admin-form-actions">

                            <button
                                type="button"
                                className="admin-button"
                                disabled={saving}
                                onClick={() => {

                                    if (creating) {

                                        const confirmed =
                                            window.confirm(
                                                "공연 목록에서 실제 등록 여부를 확인하시겠습니까? 현재 입력 내용은 사라집니다."
                                            );

                                        if (confirmed) {

                                            navigate("/admin/concerts");
                                        }

                                    } else {

                                        reloadAfterConflict();
                                    }
                                }}
                            >

                                {creating
                                    ? "등록 여부 확인"
                                    : "최신 공연 정보 조회"}

                            </button>

                        </div>

                    )}


                    {/* ========================================
                        18. 저장 및 취소
                    ======================================== */}

                    <div className="admin-form-actions">

                        <button
                            type="button"
                            className="admin-button"
                            disabled={saving}
                            onClick={handleCancel}
                        >
                            취소
                        </button>


                        <button
                            type="submit"
                            className="admin-button admin-button-primary"
                            disabled={saving || saveBlocked}
                        >

                            {saving
                                ? "저장 중..."
                                : creating
                                    ? "등록"
                                    : "저장"}

                        </button>

                    </div>

                </form>

            )}

        </div>
    );
}
