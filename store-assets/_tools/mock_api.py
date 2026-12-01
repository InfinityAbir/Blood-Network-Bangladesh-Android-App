"""
Seeded mock backend for Play Store screenshot capture.

The app's `localtest` build reads base_api_url = http://localhost:8080/ and the device is
wired to this process with `adb reverse tcp:8080 tcp:8080`, so nothing here touches the
production Render backend or its database. All people/hospitals below are sample data.

Run:  python store-assets/_tools/mock_api.py
"""
import json
import re
import sys
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

PORT = 8080
now = datetime.now(timezone.utc)


def iso(days_ago=0.0, hours_ago=0.0):
    return (now - timedelta(days=days_ago, hours=hours_ago)).strftime("%Y-%m-%dT%H:%M:%SZ")


def date_only(days_ago):
    return (now - timedelta(days=days_ago)).strftime("%Y-%m-%d")


ME = {
    "id": "u-1001",
    "firstName": "Rafiul",
    "lastName": "Islam",
    "phoneNumber": "01712345678",
    "email": "rafiul.islam@example.com",
    "role": "Donor",
    "isPhoneVerified": True,
    "mustChangePassword": False,
    "createdAt": iso(120),
    "photoUrl": None,
}

MY_DONOR_PROFILE = {
    "id": "dp-1001",
    "userId": "u-1001",
    "bloodGroup": "OPositive",
    "gender": "Male",
    "dateOfBirth": "1996-04-18",
    "districtId": "d-dhaka",
    "districtName": "Dhaka",
    "upazilaId": "u-dhanmondi",
    "upazilaName": "Dhanmondi",
    "area": "Road 27, Dhanmondi",
    "customAddress": None,
    "lastDonationDate": date_only(112),
    "availabilityStatus": "Available",
    "verificationStatus": "Verified",
    "totalDonationCount": 4,
    "latitude": 23.7465,
    "longitude": 90.3760,
    "createdAt": iso(120),
}

DIVISIONS = [
    {"id": "dv-dhaka", "name": "Dhaka", "nameBn": "ঢাকা"},
    {"id": "dv-ctg", "name": "Chattogram", "nameBn": "চট্টগ্রাম"},
    {"id": "dv-raj", "name": "Rajshahi", "nameBn": "রাজশাহী"},
    {"id": "dv-khl", "name": "Khulna", "nameBn": "খুলনা"},
    {"id": "dv-syl", "name": "Sylhet", "nameBn": "সিলেট"},
    {"id": "dv-bar", "name": "Barishal", "nameBn": "বরিশাল"},
    {"id": "dv-rng", "name": "Rangpur", "nameBn": "রংপুর"},
    {"id": "dv-mym", "name": "Mymensingh", "nameBn": "ময়মনসিংহ"},
]

DISTRICTS = [
    {"id": "d-dhaka", "divisionId": "dv-dhaka", "name": "Dhaka", "nameBn": "ঢাকা"},
    {"id": "d-gazipur", "divisionId": "dv-dhaka", "name": "Gazipur", "nameBn": "গাজীপুর"},
    {"id": "d-narayanganj", "divisionId": "dv-dhaka", "name": "Narayanganj", "nameBn": "নারায়ণগঞ্জ"},
    {"id": "d-ctg", "divisionId": "dv-ctg", "name": "Chattogram", "nameBn": "চট্টগ্রাম"},
    {"id": "d-raj", "divisionId": "dv-raj", "name": "Rajshahi", "nameBn": "রাজশাহী"},
    {"id": "d-khl", "divisionId": "dv-khl", "name": "Khulna", "nameBn": "খুলনা"},
    {"id": "d-syl", "divisionId": "dv-syl", "name": "Sylhet", "nameBn": "সিলেট"},
]

UPAZILAS = [
    {"id": "u-dhanmondi", "districtId": "d-dhaka", "name": "Dhanmondi", "nameBn": "ধানমন্ডি"},
    {"id": "u-mirpur", "districtId": "d-dhaka", "name": "Mirpur", "nameBn": "মিরপুর"},
    {"id": "u-uttara", "districtId": "d-dhaka", "name": "Uttara", "nameBn": "উত্তরা"},
    {"id": "u-gulshan", "districtId": "d-dhaka", "name": "Gulshan", "nameBn": "গুলশান"},
    {"id": "u-panchlaish", "districtId": "d-ctg", "name": "Panchlaish", "nameBn": "পাঁচলাইশ"},
    {"id": "u-boalia", "districtId": "d-raj", "name": "Boalia", "nameBn": "বোয়ালিয়া"},
    {"id": "u-sonadanga", "districtId": "d-khl", "name": "Sonadanga", "nameBn": "সোনাডাঙ্গা"},
    {"id": "u-zindabazar", "districtId": "d-syl", "name": "Zindabazar", "nameBn": "জিন্দাবাজার"},
]

DONORS = [
    ("pd-1", "Nusrat", "OPositive", "Dhaka", "Mirpur", "Available", "Verified", 2.4),
    ("pd-2", "Tanvir", "OPositive", "Dhaka", "Uttara", "Available", "Verified", 6.8),
    ("pd-3", "Sumaiya", "OPositive", "Dhaka", "Gulshan", "Available", "Verified", 8.1),
    ("pd-4", "Mehedi", "ONegative", "Sylhet", "Zindabazar", "Available", "Verified", 12.5),
    ("pd-5", "Sadia", "APositive", "Dhaka", "Dhanmondi", "RecentlyDonated", "Verified", 1.2),
    ("pd-6", "Farhana", "BPositive", "Khulna", "Sonadanga", "Available", "Verified", 15.9),
    ("pd-7", "Imran", "ABPositive", "Rajshahi", "Boalia", "Available", "Unverified", 22.3),
    ("pd-8", "Arif", "ANegative", "Chattogram", "Panchlaish", "Unavailable", "Verified", 31.7),
]

MY_REQUESTS = [
    {
        "id": "br-1001",
        "requesterId": "u-1001",
        "requesterName": "Rafiul Islam",
        "bloodGroup": "OPositive",
        "unitsRequired": 2,
        "unitsFulfilled": 0,
        "hospitalName": "Dhaka Medical College Hospital",
        "hospitalAddress": "Bakshi Bazar, Dhaka 1000",
        "districtId": "d-dhaka",
        "districtName": "Dhaka",
        "upazilaId": "u-dhanmondi",
        "upazilaName": "Dhanmondi",
        "area": "Bakshi Bazar",
        "requiredBy": iso(-1),
        "urgency": "Critical",
        "patientName": "Ayesha Siddika",
        "patientRelation": "Sister",
        "contactPhone": "01712345678",
        "additionalInformation": "Patient is scheduled for surgery tomorrow morning. Please call before visiting.",
        "status": "Open",
        "completedAt": None,
        "cancelledAt": None,
        "createdAt": iso(0, 3),
    },
    {
        "id": "br-1002",
        "requesterId": "u-1001",
        "requesterName": "Rafiul Islam",
        "bloodGroup": "APositive",
        "unitsRequired": 3,
        "unitsFulfilled": 1,
        "hospitalName": "Square Hospital",
        "hospitalAddress": "18/F Bir Uttam Qazi Nuruzzaman Sarak, West Panthapath",
        "districtId": "d-dhaka",
        "districtName": "Dhaka",
        "upazilaId": "u-dhanmondi",
        "upazilaName": "Dhanmondi",
        "area": "Panthapath",
        "requiredBy": iso(-3),
        "urgency": "Urgent",
        "patientName": "Kamrul Hasan",
        "patientRelation": "Father",
        "contactPhone": "01712345678",
        "additionalInformation": "Thalassemia patient, needs regular transfusion.",
        "status": "PartiallyFulfilled",
        "completedAt": None,
        "cancelledAt": None,
        "createdAt": iso(4),
    },
    {
        "id": "br-1003",
        "requesterId": "u-1001",
        "requesterName": "Rafiul Islam",
        "bloodGroup": "BPositive",
        "unitsRequired": 1,
        "unitsFulfilled": 1,
        "hospitalName": "Evercare Hospital Dhaka",
        "hospitalAddress": "Plot 81, Block E, Bashundhara R/A",
        "districtId": "d-dhaka",
        "districtName": "Dhaka",
        "upazilaId": "u-uttara",
        "upazilaName": "Uttara",
        "area": "Bashundhara",
        "requiredBy": iso(9),
        "urgency": "Normal",
        "patientName": "Rumana Akter",
        "patientRelation": "Neighbour",
        "contactPhone": "01712345678",
        "additionalInformation": None,
        "status": "Fulfilled",
        "completedAt": iso(8),
        "cancelledAt": None,
        "createdAt": iso(12),
    },
    {
        "id": "br-1004",
        "requesterId": "u-1001",
        "requesterName": "Rafiul Islam",
        "bloodGroup": "BNegative",
        "unitsRequired": 2,
        "unitsFulfilled": 0,
        "hospitalName": "Chattogram Medical College Hospital",
        "hospitalAddress": "Panchlaish, Chattogram 4203",
        "districtId": "d-ctg",
        "districtName": "Chattogram",
        "upazilaId": "u-panchlaish",
        "upazilaName": "Panchlaish",
        "area": "Panchlaish",
        "requiredBy": iso(-2),
        "urgency": "Urgent",
        "patientName": "Sabbir Ahmed",
        "patientRelation": "Cousin",
        "contactPhone": "01712345678",
        "additionalInformation": None,
        "status": "Open",
        "completedAt": None,
        "cancelledAt": None,
        "createdAt": iso(1, 5),
    },
    {
        "id": "br-1005",
        "requesterId": "u-1001",
        "requesterName": "Rafiul Islam",
        "bloodGroup": "ONegative",
        "unitsRequired": 1,
        "unitsFulfilled": 0,
        "hospitalName": "Rajshahi Medical College Hospital",
        "hospitalAddress": "Laxmipur, Rajshahi 6000",
        "districtId": "d-raj",
        "districtName": "Rajshahi",
        "upazilaId": "u-boalia",
        "upazilaName": "Boalia",
        "area": "Boalia",
        "requiredBy": iso(14),
        "urgency": "Normal",
        "patientName": "Mahmuda Khatun",
        "patientRelation": "Aunt",
        "contactPhone": "01712345678",
        "additionalInformation": None,
        "status": "Expired",
        "completedAt": None,
        "cancelledAt": None,
        "createdAt": iso(18),
    },
]

MATCHES = [
    {
        "id": "m-1",
        "bloodRequestId": "br-2001",
        "donorId": "u-1001",
        "donorName": "Rafiul Islam",
        "donorPhone": "01712345678",
        "donorBloodGroup": "O+",
        "donorPhotoUrl": None,
        "hospitalName": "Dhaka Medical College Hospital",
        "requesterName": "Shamim Ahmed",
        "requesterPhone": "01812345678",
        "matchScore": 94,
        "distanceKm": 3.2,
        "donorResponse": "Pending",
        "contactedAt": iso(0, 2),
        "respondedAt": None,
        "acceptedAt": None,
        "createdAt": iso(0, 2),
    },
    {
        "id": "m-2",
        "bloodRequestId": "br-2002",
        "donorId": "u-1001",
        "donorName": "Rafiul Islam",
        "donorPhone": "01712345678",
        "donorBloodGroup": "O+",
        "donorPhotoUrl": None,
        "hospitalName": "United Hospital",
        "requesterName": "Tasnim Rahman",
        "requesterPhone": "01912345678",
        "matchScore": 88,
        "distanceKm": 7.6,
        "donorResponse": "Pending",
        "contactedAt": iso(0, 5),
        "respondedAt": None,
        "acceptedAt": None,
        "createdAt": iso(0, 5),
    },
    {
        "id": "m-3",
        "bloodRequestId": "br-2003",
        "donorId": "u-1001",
        "donorName": "Rafiul Islam",
        "donorPhone": "01712345678",
        "donorBloodGroup": "O+",
        "donorPhotoUrl": None,
        "hospitalName": "Bangabandhu Sheikh Mujib Medical University",
        "requesterName": "Nazmul Huda",
        "requesterPhone": "01612345678",
        "matchScore": 81,
        "distanceKm": 5.1,
        "donorResponse": "Accepted",
        "contactedAt": iso(1, 4),
        "respondedAt": iso(1, 3),
        "acceptedAt": iso(1, 3),
        "createdAt": iso(1, 4),
    },
]

NOTIFICATIONS = [
    {
        "id": "n-1",
        "type": "BloodRequestMatch",
        "title": "Urgent O+ needed nearby",
        "message": "Dhaka Medical College Hospital needs 2 units of O+ within 24 hours.",
        "relatedEntityId": "br-2001",
        "isRead": False,
        "readAt": None,
        "createdAt": iso(0, 2),
        "metadata": json.dumps({"bloodGroup": "O+"}),
    },
    {
        "id": "n-2",
        "type": "DonorAccepted",
        "title": "A donor accepted your request",
        "message": "Tanvir Ahmed accepted your A+ request at Square Hospital.",
        "relatedEntityId": "br-1002",
        "isRead": False,
        "readAt": None,
        "createdAt": iso(0, 6),
        "metadata": None,
    },
    {
        "id": "n-3",
        "type": "RequestUpdate",
        "title": "2 donors matched your request",
        "message": "Your O+ request at Dhaka Medical College Hospital has new matches.",
        "relatedEntityId": "br-1001",
        "isRead": False,
        "readAt": None,
        "createdAt": iso(1, 1),
        "metadata": None,
    },
    {
        "id": "n-4",
        "type": "Availability",
        "title": "You are marked available",
        "message": "Requesters in Dhanmondi can now contact you for O+ donations.",
        "relatedEntityId": None,
        "isRead": True,
        "readAt": iso(2),
        "createdAt": iso(2, 3),
        "metadata": json.dumps({"availabilityStatus": "Available"}),
    },
    {
        "id": "n-5",
        "type": "System",
        "title": "Thank you for donating",
        "message": "You have completed 4 donations. You can donate again in 2 weeks.",
        "relatedEntityId": None,
        "isRead": True,
        "readAt": iso(6),
        "createdAt": iso(7),
        "metadata": None,
    },
]

QUESTIONS = [
    {
        "id": "q-1",
        "questionEn": "Are you at least 18 years old?",
        "questionBn": "আপনার বয়স কি অন্তত ১৮ বছর?",
        "questionBanglish": "Apnar boyosh ki ontoto 18 bochor?",
        "questionType": "yesno",
        "unit": None,
        "minValue": None,
        "maxValue": None,
    },
    {
        "id": "q-2",
        "questionEn": "Do you weigh at least 50 kg?",
        "questionBn": "আপনার ওজন কি অন্তত ৫০ কেজি?",
        "questionBanglish": "Apnar wazan ki ontoto 50 kg?",
        "questionType": "yesno",
        "unit": "kg",
        "minValue": 50,
        "maxValue": None,
    },
    {
        "id": "q-3",
        "questionEn": "Have you donated blood in the last 3 months?",
        "questionBn": "গত ৩ মাসে কি রক্ত দিয়েছেন?",
        "questionBanglish": "Goto 3 mash e ki rokto diyechen?",
        "questionType": "yesno",
        "unit": None,
        "minValue": None,
        "maxValue": None,
    },
    {
        "id": "q-4",
        "questionEn": "Do you have any fever or infection right now?",
        "questionBn": "আপনার কি এখন জ্বর বা সংক্রমণ আছে?",
        "questionBanglish": "Apnar ki ekhon jor ba shongkromon ache?",
        "questionType": "yesno",
        "unit": None,
        "minValue": None,
        "maxValue": None,
    },
    {
        "id": "q-5",
        "questionEn": "Are you taking any antibiotics or blood thinners?",
        "questionBn": "আপনি কি কোনো অ্যান্টিবায়োটিক বা রক্ত পাতলা করার ঔষধ খাচ্ছেন?",
        "questionBanglish": "Apni ki kono antibiotic ba rokto patla korar oushod khacchen?",
        "questionType": "yesno",
        "unit": None,
        "minValue": None,
        "maxValue": None,
    },
]

ELIGIBILITY_RESULT = {
    "isEligible": True,
    "score": 92,
    "checks": [
        {"questionId": "q-1", "passed": True, "message": "Age requirement met", "messageBn": "বয়সের শর্ত পূরণ হয়েছে"},
        {"questionId": "q-2", "passed": True, "message": "Weight requirement met", "messageBn": "ওজনের শর্ত পূরণ হয়েছে"},
        {"questionId": "q-3", "passed": True, "message": "Enough time since last donation", "messageBn": "শেষ রক্তদানের পর যথেষ্ট সময় হয়েছে"},
        {"questionId": "q-4", "passed": True, "message": "No active infection", "messageBn": "কোনো চলমান সংক্রমণ নেই"},
        {"questionId": "q-5", "passed": True, "message": "No conflicting medication", "messageBn": "কোনো বাধাদানকারী ঔষধ নেই"},
    ],
    "recommendationBn": "আপনি রক্তদানের জন্য উপযুক্ত। নিকটস্থ দাতা কেন্দ্রে যোগাযোগ করুন।",
    "recommendationEn": "You are eligible to donate. Please contact a nearby donation centre and stay hydrated.",
}

CHAT_REPLY = (
    "Blood can usually be donated every 3 months (12 weeks). After donating, rest for 10–15 minutes, "
    "drink plenty of water, and avoid heavy lifting for the rest of the day. If you feel dizzy, sit or "
    "lie down with your legs raised. Your body replaces the plasma within 24–48 hours and the red cells "
    "in about 4–6 weeks."
)


def public_donors():
    out = []
    for (pid, name, group, district, upazila, availability, verification, km) in DONORS:
        out.append(
            {
                "id": pid,
                "firstName": name,
                "bloodGroup": group,
                "districtName": district,
                "upazilaName": upazila,
                "area": None,
                "availabilityStatus": availability,
                "verificationStatus": verification,
                "distanceKm": km,
                "photoUrl": None,
                "districtId": next(d["id"] for d in DISTRICTS if d["name"] == district),
                "upazilaId": next((u["id"] for u in UPAZILAS if u["name"] == upazila), "u-dhanmondi"),
            }
        )
    return out


def paged(items, page=1, page_size=20):
    start = (page - 1) * page_size
    chunk = items[start:start + page_size]
    total_pages = max(1, (len(items) + page_size - 1) // page_size)
    return {
        "items": chunk,
        "totalCount": len(items),
        "page": page,
        "pageSize": page_size,
        "totalPages": total_pages,
        "hasPrevious": page > 1,
        "hasNext": page < total_pages,
    }


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        sys.stderr.write("%s %s\n" % (self.command, self.path))

    def _send(self, payload, code=200):
        body = json.dumps(payload).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _body(self):
        length = int(self.headers.get("Content-Length") or 0)
        if not length:
            return {}
        try:
            return json.loads(self.rfile.read(length) or b"{}")
        except Exception:
            return {}

    def do_GET(self):
        self.route("GET")

    def do_POST(self):
        self.route("POST")

    def do_PUT(self):
        self.route("PUT")

    def do_PATCH(self):
        self.route("PATCH")

    def do_DELETE(self):
        self.route("DELETE")

    def route(self, method):
        # Always drain the request body first: this server speaks HTTP/1.1 keep-alive, and an
        # unread body left in the buffer would be parsed as the next request line.
        payload = self._body()
        url = urlparse(self.path)
        path = url.path
        q = parse_qs(url.query)
        page = int(q.get("page", ["1"])[0] or 1)
        page_size = int(q.get("pageSize", ["20"])[0] or 20)

        if path in ("/api/auth/login", "/api/auth/register", "/api/auth/refresh"):
            return self._send({"accessToken": "mock-access", "refreshToken": "mock-refresh", "user": ME})

        if path == "/api/auth/me":
            return self._send(ME)

        if path == "/api/auth/logout":
            return self._send({"message": "ok"})

        if path == "/api/donors/me/profile":
            return self._send(MY_DONOR_PROFILE)

        if path == "/api/donors/me/availability":
            MY_DONOR_PROFILE["availabilityStatus"] = payload.get("availabilityStatus", "Available")
            return self._send(MY_DONOR_PROFILE)

        if path == "/api/donors/search":
            donors = public_donors()
            group = q.get("bloodGroup", [None])[0]
            if group:
                donors = [d for d in donors if d["bloodGroup"] == group]
            return self._send(paged(donors, page, page_size))

        if path == "/api/blood-requests/my":
            return self._send(paged(MY_REQUESTS, page, page_size))

        m = re.match(r"^/api/blood-requests/([^/]+)$", path)
        if m:
            for r in MY_REQUESTS:
                if r["id"] == m.group(1):
                    return self._send(r)
            return self._send({"message": "Not found"}, 404)

        m = re.match(r"^/api/matches/request/([^/]+)$", path)
        if m:
            return self._send([x for x in MATCHES if x["bloodRequestId"] == m.group(1)])

        if path == "/api/matches/donor":
            return self._send(MATCHES)

        if path == "/api/notifications":
            kind = q.get("type", [None])[0]
            items = [n for n in NOTIFICATIONS if not kind or n["type"] == kind]
            return self._send(items)

        if path == "/api/notifications/unread-count":
            return self._send({"count": sum(1 for n in NOTIFICATIONS if not n["isRead"])})

        if path == "/api/locations/divisions":
            return self._send(DIVISIONS)

        if path == "/api/locations/districts":
            div = q.get("divisionId", [None])[0]
            return self._send([d for d in DISTRICTS if not div or d["divisionId"] == div])

        if path == "/api/locations/upazilas":
            dist = q.get("districtId", [None])[0]
            return self._send([u for u in UPAZILAS if not dist or u["districtId"] == dist])

        if path == "/api/ai/eligibility/questions":
            return self._send(QUESTIONS)

        if path == "/api/ai/eligibility/state":
            return self._send({"message": "No saved state"}, 404)

        if path == "/api/ai/eligibility/check":
            return self._send(ELIGIBILITY_RESULT)

        if path == "/api/chat":
            return self._send({"reply": CHAT_REPLY})

        if path == "/api/developer-info":
            return self._send(
                {
                    "name": "Abir Hossain",
                    "role": "Android Developer",
                    "email": "support@bloodnetworkbd.com",
                    "phone": None,
                    "linkedInUrl": "https://www.linkedin.com/in/infinityabir",
                    "githubUrl": "https://github.com/infinityabir",
                    "portfolioUrl": "https://infinityabir.github.io",
                    "photoUrl": None,
                }
            )

        if path == "/api/push/tokens":
            return self._send({"message": "ok"})

        if path == "/api/reports":
            return self._send({"message": "ok"})

        sys.stderr.write("  (unhandled, returning empty object)\n")
        return self._send({})


if __name__ == "__main__":
    server = ThreadingHTTPServer(("127.0.0.1", PORT), Handler)
    sys.stderr.write("mock API on http://127.0.0.1:%d\n" % PORT)
    server.serve_forever()
