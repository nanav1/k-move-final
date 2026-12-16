
import { useState } from "react";

import {
    useParams,
    useNavigate
} from "react-router-dom";

import {
    useAdminConcertEditorController
} from "../../controllers/admin/useAdminConcertEditorController";

import {
    concertStatusLabels,
    mockArtists,
    newArtist,
    newSession,
    newTicket,
    newPrice,
    toConcertCard,
    isLinked
} from "../../models/admin/adminConcertsModel";

import ConcertCard from "../../components/music/ConcertCard";
import TicketCard from "../../components/concert/TicketCard";
import SetlistSection from "../../components/concert/SetlistSection";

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

                        <option key={key} value={key}>
                            {text}
                        </option>

                    )
                )}

            </select>

        </label>
    );
}


// ========================================
// 2. 공연 등록 및 수정 입력 항목
// ========================================

// 전체 공연 등록 항목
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


// 기존 공연 수정 시 표시할 항목
const editableConcertFields = [
    "title",
    "startDate",
    "endDate",
    "venue",
    "imageUrl"
];


// 공연 회차 입력 항목
const sessionFields = [
    ["공연 날짜", "concertDate", "date"],
    ["시작 시간", "startTime", "time"],
    ["종료 시간", "endTime", "time"],
    ["공연장", "venue", "text"],
    ["개최 지역", "region", "text"]
];


// 예매 정보 입력 항목
const ticketFields = [
    ["예매처", "platform", "text"],
    ["예매 시작 일시", "startDate", "datetime-local"],
    ["예매 종료 일시", "endDate", "datetime-local"],
    ["예매 조건", "conditions", "text"],
    ["예매 링크", "bookingUrl", "url"]
];


// 티켓 가격 입력 항목
const priceFields = [
    ["좌석 등급", "seatType", "text"],
    ["가격", "price", "number"],
    ["통화", "currency", "text"]
];


// 예매 유형
const ticketTypeLabels = {
    PRESALE: "선예매",
    GENERAL: "일반예매",
    OTHER: "기타"
};


// 예매 상태
const ticketStatusLabels = {
    UPCOMING: "예정",
    ONGOING: "진행 중",
    ENDED: "종료",
    CANCELED: "취소",
    UNKNOWN: "미확인"
};


// ========================================
// 3. 아티스트 검색 및 연계
// ========================================

function ArtistEditor({
    artist,
    onChange,
    onRemove
}) {

    const [keyword, setKeyword] = useState("");

    const results = mockArtists.filter(item =>
        item.name.toLowerCase().includes(
            keyword.trim().toLowerCase()
        )
    );


    const options = {
        "": "미연계",

        ...Object.fromEntries(
            results.map(item => [
                item.artistId,
                item.name
            ])
        )
    };


    // 기존 연결된 아티스트 유지
    if (artist.artistId) {

        options[artist.artistId] =
            mockArtists.find(item =>
                item.artistId === artist.artistId
            )?.name ?? artist.artistId;

    }


    return (
        <div className="admin-repeat-item">

            <div className="admin-form-grid">

                <Field
                    label="아티스트 원문 명칭"
                    value={artist.name}
                    required
                    onChange={name =>
                        onChange({
                            ...artist,
                            name
                        })
                    }
                />

                <Field
                    label="아티스트 검색"
                    value={keyword}
                    onChange={setKeyword}
                />

                <SelectField
                    label="아티스트 연결"
                    value={artist.artistId}
                    options={options}
                    onChange={artistId =>
                        onChange({
                            ...artist,
                            artistId
                        })
                    }
                />

            </div>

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
// 4. 세트리스트 읽기 전용 조회
// ========================================

function ReadOnlySetlist({ data }) {

    const [selectedId, setSelectedId] =
        useState(null);

    const sessions = data?.sessions ?? [];

    const selected = sessions.find(
        item => item.sessionId === selectedId
    ) ?? sessions[0];


    const dates = [
        ...new Set(
            sessions
                .map(item => item.concertDate)
                .filter(Boolean)
        )
    ].sort();


    return (
        <SetlistSection

            dates={dates}

            selectedDate={
                selected?.concertDate ?? ""
            }

            sessions={sessions.filter(item =>
                item.concertDate === selected?.concertDate
            )}

            selectedSessionId={
                selected?.sessionId ?? null
            }

            changeDate={date =>
                setSelectedId(
                    sessions.find(item =>
                        item.concertDate === date
                    )?.sessionId ?? null
                )
            }

            changeSession={setSelectedId}

            setlist={
                (data?.setlist ?? []).filter(item =>
                    item.sessionId === selected?.sessionId
                )
            }

            showAll={true}
            hasMore={false}

        />
    );
}


// ========================================
// 5. 공연 상세 관리자 화면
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
        notice,

        load,
        startEdit,
        cancelEdit,
        save

    } = useAdminConcertEditorController(
        mode,
        concertId
    );


    // ========================================
    // 6. 공연 기본 정보 변경
    // ========================================

    function updateConcert(field, value) {

        setDraft(prev => ({
            ...prev,

            concert: {
                ...prev.concert,
                [field]: value
            }
        }));

    }


    // 아티스트 변경
    function updateArtists(artists) {

        updateConcert("artists", artists);

    }


    // 회차 및 예매 목록 변경
    function updateList(field, items) {

        setDraft(prev => ({
            ...prev,
            [field]: items
        }));

    }


    // 공연 회차 변경
    function updateSession(index, field, value) {

        setDraft(prev => ({
            ...prev,

            sessions: prev.sessions.map((item, i) =>
                i === index
                    ? {
                        ...item,
                        [field]: value
                    }
                    : item
            )
        }));

    }


    // 예매 정보 변경
    function updateTicket(index, field, value) {

        setDraft(prev => ({
            ...prev,

            tickets: prev.tickets.map((item, i) =>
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
    // 7. 공연 회차 제거
    // ========================================

    function removeSession(sessionId) {

        // 세트리스트 연결 여부 확인
        if (draft.setlist.some(item =>
            item.sessionId === sessionId
        )) {

            window.alert(
                "세트리스트가 연결된 회차는 제거할 수 없습니다."
            );

            return;
        }


        // 예매 정보 연결 여부 확인
        if (draft.tickets.some(item =>
            String(item.sessionId) === String(sessionId)
        )) {

            window.alert(
                "연결된 예매 정보를 먼저 수정해주세요."
            );

            return;
        }


        updateList(
            "sessions",

            draft.sessions.filter(item =>
                item.sessionId !== sessionId
            )
        );

    }


    // ========================================
    // 8. 저장 및 취소
    // ========================================

    async function handleSubmit(event) {

        const savedId = await save(event);

        // 신규 등록 완료 후 상세 화면 이동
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
    // 9. 조회 상태 처리
    // ========================================

    if (loading) {

        return <Loading />;

    }


    if (error) {

        return (
            <ErrorMessage
                message={error}
                onRetry={load}
            />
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
    // 10. 화면 구성
    // ========================================

    return (
        <div className="admin-management concert-detail-page admin-concert-editor">

            {/* 페이지 제목 */}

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


            {/* Mock 데이터 안내 */}

            <p className="concert-preview-notice">
                화면 확인용 테스트 데이터입니다.
                실제 서버에는 저장되지 않습니다.
            </p>


            {notice && (
                <p role="status">{notice}</p>
            )}


            {/* ========================================
                11. 공연 상세 조회 모드
            ======================================== */}

            {!draft && data && (

                <>

                    <div className="admin-form-actions">

                        <button
                            type="button"
                            className="admin-button admin-button-primary"
                            onClick={startEdit}
                        >
                            정보 수정
                        </button>

                    </div>


                    {/* 기존 공연 상세 컴포넌트 */}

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


                    {/* 세트리스트 조회 */}

                    <ReadOnlySetlist data={data} />


                    {/* 공연 후기 조회 */}

                    <section className="concert-review-section">

                        <h3>공연 후기</h3>

                        <EmptyState
                            message="공개 후기 조회는 API 연동 후 제공됩니다."
                        />

                    </section>


                    {/* 관리자 설정 조회 */}

                    <section className="admin-panel admin-concert-settings">

                        <h2>관리자 설정</h2>

                        <p>

                            아티스트 연계 상태:
                            {" "}

                            {isLinked(concert)
                                ? "연계 완료"
                                : "미연계"}

                        </p>

                        <p>

                            정보 출처:
                            {" "}
                            {concert.source || "미확인"}

                        </p>

                        <p>

                            자동 갱신:
                            {" "}

                            {concert.autoUpdate
                                ? "허용"
                                : "수정 정보 보호"}

                        </p>

                    </section>

                </>

            )}


            {/* ========================================
                12. 공연 등록 및 수정 모드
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

                                        // 신규 등록: 전체 항목
                                        // 기존 수정: 주요 항목만

                                        .filter(([, field]) =>
                                            creating ||
                                            editableConcertFields.includes(field)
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
                            13. 출연 아티스트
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


                            {concert.artists.map((artist, index) => (

                                <ArtistEditor

                                    key={artist.key}

                                    artist={artist}

                                    onChange={value =>
                                        updateArtists(
                                            concert.artists.map(
                                                (item, i) =>
                                                    i === index
                                                        ? value
                                                        : item
                                            )
                                        )
                                    }

                                    onRemove={() =>
                                        updateArtists(
                                            concert.artists.filter(
                                                (_, i) => i !== index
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
                            14. 공연 회차
                        ======================================== */}

                        <section className="admin-panel">

                            <div className="admin-panel-header">

                                <h2>공연 회차</h2>

                                <button
                                    type="button"
                                    className="admin-button"
                                    onClick={() =>
                                        updateList("sessions", [
                                            ...draft.sessions,
                                            newSession()
                                        ])
                                    }
                                >
                                    + 추가
                                </button>

                            </div>


                            {draft.sessions.map((session, index) => (

                                <div
                                    key={session.sessionId}
                                    className="admin-repeat-item"
                                >

                                    <h3>{index + 1}회차</h3>

                                    <div className="admin-form-grid">

                                        {sessionFields

                                            // 기존 수정에서는
                                            // 개최 지역 입력창 제외

                                            .filter(([, field]) =>
                                                creating ||
                                                field !== "region"
                                            )

                                            .map(([label, field, type]) => (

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

                                            ))}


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

                            ))}


                            {draft.sessions.length === 0 && (

                                <EmptyState
                                    message="확인된 공연 회차가 없습니다."
                                />

                            )}

                        </section>


                        {/* ========================================
                            15. 예매 정보
                        ======================================== */}

                        <section className="admin-panel">

                            <div className="admin-panel-header">

                                <h2>예매 정보</h2>

                                <button
                                    type="button"
                                    className="admin-button"
                                    onClick={() =>
                                        updateList("tickets", [
                                            ...draft.tickets,
                                            newTicket()
                                        ])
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

                                    <h3>예매 정보 {index + 1}</h3>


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

                                            // 예매 조건은 등록 시에만 표시

                                            .filter(([, field]) =>
                                                creating ||
                                                field !== "conditions"
                                            )

                                            .map(([label, field, type]) => (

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

                                            ))}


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


                                        <SelectField

                                            label="관련 공연 회차"

                                            value={ticket.sessionId}

                                            options={{

                                                "": "회차 미지정",

                                                ...Object.fromEntries(
                                                    draft.sessions.map(
                                                        (session, i) => [

                                                            session.sessionId,

                                                            `${i + 1}회차 · ${
                                                                session.concertDate ||
                                                                "날짜 미확인"
                                                            }`

                                                        ]
                                                    )
                                                )

                                            }}

                                            onChange={value =>
                                                updateTicket(
                                                    index,
                                                    "sessionId",
                                                    value
                                                )
                                            }

                                        />

                                    </div>


                                    {/* ========================================
                                        티켓 가격
                                    ======================================== */}

                                    <div className="admin-panel-header">

                                        <h3>티켓 가격</h3>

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


                                    {ticket.prices.map((price, priceIndex) => (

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

                                    ))}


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
                            16. 출처 및 자동 갱신
                        ======================================== */}

                        <section className="admin-panel">

                            <h2>

                                {creating
                                    ? "출처 및 자동 갱신"
                                    : "자동 갱신 설정"}

                            </h2>


                            {/* 출처 정보는 신규 등록에서만 표시 */}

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

                                자동 갱신을 해제하면 관리자가 직접
                                수정한 정보를 보호하도록 설정합니다.

                            </p>

                        </section>

                    </fieldset>


                    {/* ========================================
                        17. 저장 오류
                    ======================================== */}

                    {saveError && (

                        <p
                            className="admin-status-danger"
                            role="alert"
                        >
                            {saveError}
                        </p>

                    )}


                    {/* ========================================
                        18. 저장 및 취소 버튼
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
                            disabled={saving}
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
