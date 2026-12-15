import api from "./client";

// 후기 이미지 업로드
export async function uploadReviewImage(file) {

    const formData = new FormData();

    formData.append("file", file);

    const response = await api.post(
        "/images",
        formData,
        {
            timeout: 60000
        }
    );

    const objectKey = response.data?.data?.objectKey;

    if (!response.data?.success || !objectKey) {
        throw new Error("이미지 업로드에 실패했습니다.");
    }

    return `/api/images/${objectKey}`;
}