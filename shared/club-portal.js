const CLUB_CONFIG = window.CLUB_PORTAL_CONFIG || {};
const savedApiBaseUrl = (localStorage.getItem("apiBaseUrl") || "http://localhost:8081/api").trim().replace(/\/+$/, "");
const CLUB_API_BASE_URL = savedApiBaseUrl.endsWith("/api") ? savedApiBaseUrl : `${savedApiBaseUrl}/api`;
const CLUB_ACTOR_USER_ID = Number(localStorage.getItem(CLUB_CONFIG.userIdKey) || String(CLUB_CONFIG.defaultUserId || 0));
const CLUB_CAN_CREATE = Boolean(CLUB_CONFIG.canCreateClub);
let clubState = {
    clubs: [],
    selectedClub: null,
    selectedCandidates: [],
    coreCandidates: [],
    activeTab: "NOTICE"
};

const sidebar = document.getElementById("sidebar");
const topbar = document.getElementById("topbar");
const main = document.getElementById("main");
const toggleBtn = document.getElementById("toggleBtn");
const clubsList = document.getElementById("clubsList");
const clubDetail = document.getElementById("clubDetail");
const clubGrid = document.getElementById("clubGrid");
const statusMessage = document.getElementById("statusMessage");
const detailStatusMessage = document.getElementById("detailStatusMessage");

function showStatus(target, message, type = "info") {
    target.textContent = message;
    target.className = `status-message ${type}`;
    target.classList.remove("hidden");
}

function hideStatus(target) {
    target.classList.add("hidden");
}

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

function formatDate(value) {
    if (!value) {
        return "";
    }
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString();
}

function dataUrlToBlobUrl(dataUrl) {
    const [meta, base64] = String(dataUrl || "").split(",");
    if (!meta || !base64) {
        throw new Error("Invalid file data");
    }
    const mimeMatch = meta.match(/data:(.*?);base64/);
    const mimeType = mimeMatch ? mimeMatch[1] : "application/octet-stream";
    const binary = atob(base64);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i += 1) {
        bytes[i] = binary.charCodeAt(i);
    }
    return URL.createObjectURL(new Blob([bytes], { type: mimeType }));
}

function getMediaHtml(post) {
    const attachment = post.attachmentUrl;
    const type = attachment?.startsWith("data:image") ? "image" : attachment?.startsWith("data:video") ? "video" : attachment?.startsWith("data:application/pdf") ? "pdf" : "";
    if (type === "image") {
        return `<div class="${post.postType === "NOTICE" ? "notice-media" : "event-media"}"><img src="${attachment}" alt="${escapeHtml(post.title)}"></div>`;
    }
    if (type === "video") {
        return `<div class="${post.postType === "NOTICE" ? "notice-media" : "event-media"}"><video src="${attachment}" controls></video></div>`;
    }
    return "";
}

function getOpenButton(post) {
    if (post.attachmentUrl?.startsWith("data:application/pdf")) {
        return `<button type="button" class="open-btn" onclick="openClubPdf('${escapeHtml(post.attachmentUrl)}')">Open PDF</button>`;
    }
    if (post.externalUrl) {
        return `<a class="open-btn" href="${post.externalUrl}" target="_blank" rel="noopener">Open Link</a>`;
    }
    return "";
}

window.openClubPdf = function openClubPdf(dataUrl) {
    try {
        const blobUrl = dataUrlToBlobUrl(dataUrl);
        window.open(blobUrl, "_blank", "noopener");
        setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
    } catch (error) {
        console.error(error);
    }
};

async function apiFetch(path, options = {}) {
    const response = await fetch(`${CLUB_API_BASE_URL}${path}`, options);
    if (!response.ok) {
        throw new Error((await response.text()) || "Request failed");
    }
    if (response.status === 204) {
        return null;
    }
    const contentType = response.headers.get("content-type") || "";
    if (!contentType.includes("application/json")) {
        return null;
    }
    return response.json();
}

async function readFileAsDataUrl(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = () => reject(new Error("Could not read file"));
        reader.readAsDataURL(file);
    });
}

function renderClubs(filter = "") {
    const visibleClubs = clubState.clubs.filter((club) =>
        [club.name, club.description, club.department].some((value) => String(value || "").toLowerCase().includes(filter.toLowerCase()))
    );
    if (!visibleClubs.length) {
        clubGrid.innerHTML = '<div class="empty-state">No clubs found.</div>';
        return;
    }
    clubGrid.innerHTML = visibleClubs.map((club) => `
        <div class="club-card" onclick="openClub(${club.id})">
            <div class="club-icon"><i class="fa-solid fa-users"></i></div>
            <div style="flex:1;">
                <strong>${escapeHtml(club.name)}</strong>
                ${club.department ? `<div class="empty-state">${escapeHtml(club.department)}</div>` : ""}
                <p class="notice-text">${escapeHtml(club.description || "")}</p>
                <div class="club-meta">
                    <span>${club.memberCount || 0} members</span>
                    <span>${club.eventCount || 0} events</span>
                    <span>${club.noticeCount || 0} notices</span>
                </div>
            </div>
        </div>
    `).join("");
}

async function loadClubs() {
    try {
        hideStatus(statusMessage);
        clubState.clubs = await apiFetch(`/clubs?actorUserId=${CLUB_ACTOR_USER_ID}`);
        renderClubs(document.getElementById("clubSearch").value);
    } catch (error) {
        console.error(error);
        showStatus(statusMessage, error.message || "Could not load clubs", "error");
    }
}

function renderMembers(club) {
    const coreMembers = document.getElementById("coreMembers");
    if (!club.coreMembers?.length) {
        coreMembers.innerHTML = '<div class="empty-state">No core members yet.</div>';
        return;
    }
    coreMembers.innerHTML = club.coreMembers.map((member) => `
        <span class="member-chip">
            <span>${escapeHtml(member.fullName)}</span>
            ${club.currentUserRole === "PRESIDENT" ? `<button class="danger-btn" style="padding:4px 8px;" onclick="removeCoreMember(${member.userId})">Remove</button>` : ""}
        </span>
    `).join("");
}

function renderPosts(type, posts) {
    const container = document.getElementById(type === "NOTICE" ? "noticePosts" : "eventPosts");
    if (!posts.length) {
        container.innerHTML = `<div class="empty-state">No ${type.toLowerCase()}s posted yet.</div>`;
        return;
    }
    container.innerHTML = posts.map((post) => {
        const media = getMediaHtml(post);
        const openButton = getOpenButton(post);
        const deleteButton = post.canDelete ? `<button class="danger-btn" onclick="deleteClubPost(${post.id}, '${post.postType}')">Delete</button>` : "";
        const iconClass = type === "NOTICE" ? "fa-file-lines" : "fa-calendar-days";
        const cardClass = type === "NOTICE" ? "notice-card" : "event-card";
        const topClass = type === "NOTICE" ? "notice-top" : "event-top";
        const textClass = type === "NOTICE" ? "notice-text" : "event-text";
        const metaClass = type === "NOTICE" ? "notice-meta" : "event-meta";
        const titleClass = type === "NOTICE" ? "notice-title" : "event-title";
        const iconWrapClass = type === "NOTICE" ? "notice-icon" : "event-icon";
        const dividerClass = type === "NOTICE" ? "notice-divider" : "event-divider";
        const actionClass = type === "NOTICE" ? "notice-actions" : "event-actions";
        return `
            <div class="${cardClass}">
                <div class="${topClass}">
                    <div class="${iconWrapClass}"><i class="fa-solid ${iconClass}"></i></div>
                    <div style="flex:1;">
                        <div class="${titleClass}">${escapeHtml(post.title)}</div>
                        <div class="${textClass}">${escapeHtml(post.description)}</div>
                        <div class="${metaClass}">
                            <span>${escapeHtml(post.createdByName)}</span>
                            <span>${escapeHtml(formatDate(post.createdAt))}</span>
                            <span class="${type === "NOTICE" ? "notice-type" : "event-type"}">${type}</span>
                        </div>
                        ${media}
                    </div>
                </div>
                <div class="${dividerClass}"></div>
                <div class="${actionClass}">
                    ${openButton}
                    ${deleteButton}
                </div>
            </div>
        `;
    }).join("");
}

async function loadClubPosts(clubId) {
    const [noticePosts, eventPosts] = await Promise.all([
        apiFetch(`/clubs/${clubId}/posts?type=NOTICE&actorUserId=${CLUB_ACTOR_USER_ID}`),
        apiFetch(`/clubs/${clubId}/posts?type=EVENT&actorUserId=${CLUB_ACTOR_USER_ID}`)
    ]);
    renderPosts("NOTICE", noticePosts || []);
    renderPosts("EVENT", eventPosts || []);
}

window.openClub = async function openClub(clubId) {
    try {
        hideStatus(detailStatusMessage);
        clubState.selectedClub = await apiFetch(`/clubs/${clubId}?actorUserId=${CLUB_ACTOR_USER_ID}`);
        clubsList.classList.add("hidden");
        clubDetail.classList.remove("hidden");
        document.getElementById("clubName").textContent = clubState.selectedClub.name;
        document.getElementById("clubDescription").textContent = clubState.selectedClub.description || "";
        document.getElementById("clubDepartment").textContent = clubState.selectedClub.department || "General";
        document.getElementById("clubPresident").textContent = clubState.selectedClub.presidentName || "Not assigned";
        document.getElementById("clubMemberCount").textContent = clubState.selectedClub.memberCount || 0;
        document.getElementById("clubNoticeCount").textContent = clubState.selectedClub.noticeCount || 0;
        document.getElementById("clubEventCount").textContent = clubState.selectedClub.eventCount || 0;
        document.getElementById("editClubBtn").classList.toggle("hidden", !clubState.selectedClub.canManageClub && clubState.selectedClub.currentUserRole !== "PRESIDENT");
        document.getElementById("postComposer").classList.toggle("hidden", !clubState.selectedClub.canPost);
        document.getElementById("coreMemberManager").classList.toggle("hidden", clubState.selectedClub.currentUserRole !== "PRESIDENT");
        renderMembers(clubState.selectedClub);
        await loadClubPosts(clubId);
        switchTab(clubState.activeTab);
    } catch (error) {
        console.error(error);
        showStatus(statusMessage, error.message || "Could not open club", "error");
    }
};

window.goBackToClubs = function goBackToClubs() {
    clubDetail.classList.add("hidden");
    clubsList.classList.remove("hidden");
    clubState.selectedClub = null;
};

window.switchTab = function switchTab(type) {
    clubState.activeTab = type;
    document.getElementById("noticeTab").classList.toggle("active", type === "NOTICE");
    document.getElementById("eventTab").classList.toggle("active", type === "EVENT");
    document.getElementById("noticePane").classList.toggle("hidden", type !== "NOTICE");
    document.getElementById("eventPane").classList.toggle("hidden", type !== "EVENT");
};

window.searchPresidentCandidates = async function searchPresidentCandidates() {
    const query = document.getElementById("presidentSearch").value.trim();
    if (!query) {
        document.getElementById("presidentCandidates").innerHTML = "";
        return;
    }
    clubState.selectedCandidates = await apiFetch(`/clubs/member-candidates?actorUserId=${CLUB_ACTOR_USER_ID}&q=${encodeURIComponent(query)}`);
    document.getElementById("presidentCandidates").innerHTML = clubState.selectedCandidates.map((user) => `
        <div class="candidate-item">
            <div>
                <strong>${escapeHtml(user.fullName)}</strong>
                <div class="empty-state">${escapeHtml(user.email)} • ${escapeHtml(user.role)}</div>
            </div>
            <button class="primary-btn" onclick="selectPresidentCandidate(${user.id}, '${escapeHtml(user.fullName)}', '${escapeHtml(user.email)}')">Select</button>
        </div>
    `).join("");
};

window.selectPresidentCandidate = function selectPresidentCandidate(userId, fullName, email) {
    document.getElementById("presidentUserId").value = userId;
    document.getElementById("presidentSelected").textContent = `${fullName} (${email})`;
    document.getElementById("presidentCandidates").innerHTML = "";
};

window.toggleCreateClubForm = function toggleCreateClubForm() {
    document.getElementById("createClubForm").classList.toggle("hidden");
};

window.createClub = async function createClub() {
    try {
        const payload = {
            actorUserId: CLUB_ACTOR_USER_ID,
            hodUserId: CLUB_ACTOR_USER_ID,
            name: document.getElementById("createClubName").value.trim(),
            description: document.getElementById("createClubDescription").value.trim(),
            presidentUserId: Number(document.getElementById("presidentUserId").value || "0")
        };
        if (!payload.name || !payload.description || !payload.presidentUserId) {
            showStatus(statusMessage, "Enter club name, description, and select a president.", "error");
            return;
        }
        await apiFetch("/clubs", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
        showStatus(statusMessage, "Club created successfully.");
        document.getElementById("createClubForm").classList.add("hidden");
        await loadClubs();
    } catch (error) {
        console.error(error);
        showStatus(statusMessage, error.message || "Could not create club", "error");
    }
};

window.saveClubProfile = async function saveClubProfile() {
    try {
        const payload = {
            actorUserId: CLUB_ACTOR_USER_ID,
            name: document.getElementById("editClubName").value.trim(),
            description: document.getElementById("editClubDescription").value.trim(),
            department: document.getElementById("editClubDepartment").value.trim()
        };
        const updated = await apiFetch(`/clubs/${clubState.selectedClub.id}`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
        clubState.selectedClub = updated;
        document.getElementById("editClubPanel").classList.add("hidden");
        await openClub(updated.id);
        showStatus(detailStatusMessage, "Club profile updated.");
    } catch (error) {
        console.error(error);
        showStatus(detailStatusMessage, error.message || "Could not update club", "error");
    }
};

window.toggleEditClubPanel = function toggleEditClubPanel() {
    const panel = document.getElementById("editClubPanel");
    panel.classList.toggle("hidden");
    if (!panel.classList.contains("hidden") && clubState.selectedClub) {
        document.getElementById("editClubName").value = clubState.selectedClub.name || "";
        document.getElementById("editClubDescription").value = clubState.selectedClub.description || "";
        const editClubDepartment = document.getElementById("editClubDepartment");
        if (editClubDepartment) {
            editClubDepartment.value = clubState.selectedClub.department || "";
        }
    }
};

window.searchCoreCandidates = async function searchCoreCandidates() {
    const query = document.getElementById("coreSearch").value.trim();
    if (!query || !clubState.selectedClub) {
        document.getElementById("coreCandidates").innerHTML = "";
        return;
    }
    clubState.coreCandidates = await apiFetch(`/clubs/member-candidates?actorUserId=${CLUB_ACTOR_USER_ID}&clubId=${clubState.selectedClub.id}&q=${encodeURIComponent(query)}`);
    document.getElementById("coreCandidates").innerHTML = clubState.coreCandidates.map((user) => `
        <div class="candidate-item">
            <div>
                <strong>${escapeHtml(user.fullName)}</strong>
                <div class="empty-state">${escapeHtml(user.email)} • ${escapeHtml(user.role)}</div>
            </div>
            <button class="primary-btn" onclick="addCoreMember(${user.id})">Add</button>
        </div>
    `).join("");
};

window.addCoreMember = async function addCoreMember(userId) {
    try {
        await apiFetch(`/clubs/${clubState.selectedClub.id}/members/core`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ actorUserId: CLUB_ACTOR_USER_ID, memberUserId: userId })
        });
        await openClub(clubState.selectedClub.id);
        showStatus(detailStatusMessage, "Core member added.");
    } catch (error) {
        console.error(error);
        showStatus(detailStatusMessage, error.message || "Could not add core member", "error");
    }
};

window.removeCoreMember = async function removeCoreMember(userId) {
    try {
        await apiFetch(`/clubs/${clubState.selectedClub.id}/members/core/${userId}?actorUserId=${CLUB_ACTOR_USER_ID}`, { method: "DELETE" });
        await openClub(clubState.selectedClub.id);
        showStatus(detailStatusMessage, "Core member removed.");
    } catch (error) {
        console.error(error);
        showStatus(detailStatusMessage, error.message || "Could not remove core member", "error");
    }
};

window.submitClubPost = async function submitClubPost(type) {
    try {
        const titleId = type === "NOTICE" ? "noticeTitle" : "eventTitle";
        const descriptionId = type === "NOTICE" ? "noticeDescription" : "eventDescription";
        const typeId = type === "NOTICE" ? "noticeType" : "eventType";
        const fileId = type === "NOTICE" ? "noticeFile" : "eventFile";
        const urlId = type === "NOTICE" ? "noticeUrl" : "eventUrl";
        const file = document.getElementById(fileId).files[0];
        const attachmentUrl = file ? await readFileAsDataUrl(file) : "";
        const payload = {
            actorUserId: CLUB_ACTOR_USER_ID,
            postType: type,
            title: document.getElementById(titleId).value.trim(),
            description: document.getElementById(descriptionId).value.trim(),
            attachmentUrl,
            externalUrl: document.getElementById(urlId).value.trim(),
            noticeType: type === "NOTICE" ? document.getElementById(typeId).value : null,
            eventType: type === "EVENT" ? document.getElementById(typeId).value : null
        };
        await apiFetch(`/clubs/${clubState.selectedClub.id}/posts`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        showStatus(detailStatusMessage, `${type === "NOTICE" ? "Notice" : "Event"} posted successfully.`);
        await openClub(clubState.selectedClub.id);
    } catch (error) {
        console.error(error);
        showStatus(detailStatusMessage, error.message || "Could not create post", "error");
    }
};

window.deleteClubPost = async function deleteClubPost(postId, type) {
    if (!confirm("Delete this club post?")) {
        return;
    }
    try {
        await apiFetch(`/clubs/${clubState.selectedClub.id}/posts/${postId}?type=${type}&actorUserId=${CLUB_ACTOR_USER_ID}`, { method: "DELETE" });
        await openClub(clubState.selectedClub.id);
        showStatus(detailStatusMessage, "Club post deleted.");
    } catch (error) {
        console.error(error);
        showStatus(detailStatusMessage, error.message || "Could not delete post", "error");
    }
};

function applyProfile() {
    const profileName = CLUB_CONFIG.profileNameKey ? (localStorage.getItem(CLUB_CONFIG.profileNameKey) || CLUB_CONFIG.profileName) : CLUB_CONFIG.profileName;
    if (document.getElementById("profileName")) {
        document.getElementById("profileName").textContent = profileName;
    }
    if (document.getElementById("pageUserName")) {
        document.getElementById("pageUserName").textContent = profileName;
    }
    if (document.getElementById("initials")) {
        document.getElementById("initials").textContent = String(profileName).split(" ").map((word) => word[0]).join("").toUpperCase();
    }
}

function bindEvents() {
    document.getElementById("clubSearch").addEventListener("input", (event) => renderClubs(event.target.value));
    toggleBtn.addEventListener("click", () => {
        sidebar.classList.toggle("collapsed");
        main.classList.toggle("collapsed");
        topbar.classList.toggle("collapsed");
        if (sidebar.classList.contains("collapsed")) {
            toggleBtn.classList.replace("fa-angle-left", "fa-angle-right");
        } else {
            toggleBtn.classList.replace("fa-angle-right", "fa-angle-left");
        }
    });
    if (!CLUB_CAN_CREATE) {
        document.getElementById("createClubShell").classList.add("hidden");
    }
}

window.logout = function logout() {
    localStorage.clear();
    sessionStorage.clear();
    window.location.href = "../index.html";
};

applyProfile();
bindEvents();
loadClubs();
