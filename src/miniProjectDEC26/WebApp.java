package miniProjectDEC26;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class WebApp {
    record User(int id, String role) {}
    static final Map<String, User> sessions = new ConcurrentHashMap<>();

    static final Map<String, String> captchas = new ConcurrentHashMap<>();
    static final String UPLOAD = "Certificate (PDF, JPG or PNG, up to 1 MB)<input type=file required accept='.pdf,.jpg,.jpeg,.png' "
        + "onchange=\"const f=this.files[0];if(f.size>1048576){alert('File is larger than 1 MB');this.value='';return}"
        + "const r=new FileReader();r.onload=()=>this.nextElementSibling.value=r.result;r.readAsDataURL(f)\">"
        + "<input type=hidden name=file>";
    static final String SCRIPT = """
        <script>
        for (const t of document.querySelectorAll('table')) {
          const rows = () => [...t.rows].slice(1);
          const q = document.createElement('input');
          q.placeholder = 'Search this table';
          q.oninput = () => rows().forEach(r => r.hidden = !r.textContent.toLowerCase().includes(q.value.toLowerCase()));
          t.before(q);
          [...t.rows[0].cells].forEach((h, i) => { let d = 1; h.title = 'Click to sort'; h.onclick = () => {
            rows().sort((a, b) => d * (a.cells[i]?.textContent || '').localeCompare(b.cells[i]?.textContent || '', undefined, {numeric: true}))
              .forEach(r => r.parentNode.append(r)); d = -d; }; });
        }
        function googleTranslateElementInit() {
          new google.translate.TranslateElement({pageLanguage: 'en',
            includedLanguages: 'en,hi,ta,te,kn,ml,mr,bn,gu,pa,or,as,ur'}, 'lang');
        }
        </script>
        <script src="https://translate.google.com/translate_a/element.js?cb=googleTranslateElementInit"></script>
        """;
    static final String CSS = """
        @import url('https://fonts.googleapis.com/css2?family=Lato:wght@400;700&display=swap');
        *{box-sizing:border-box}
        body{margin:0;font-family:Lato,'Segoe UI',sans-serif;color:#1f2a2e;line-height:1.6;background:#fff}
        .top,nav,footer,tr:first-child,.tag{background:#038076;color:#fff}
        .top{padding:6px 8%;text-align:right;font-size:.9rem}
        .brand{display:flex;align-items:center;gap:16px;padding:14px 8%;font-size:1.8rem;font-weight:700}
        .brand small{display:block;font-size:1rem;font-weight:400}
        nav{display:flex;justify-content:center;flex-wrap:wrap;position:sticky;top:0}
        nav a{color:#fff;text-decoration:none;padding:16px 24px;text-transform:uppercase}
        nav a:hover{box-shadow:inset 0 -3px #fff}
        .news{display:flex;border:2px solid #038076;border-radius:0 30px 30px 0;margin-top:12px;background:#edf1fa;overflow:hidden}
        .tag{padding:12px 32px;font-weight:700;z-index:1}
        marquee{padding:12px;color:#038076}
        main{max-width:1100px;margin:32px auto;padding:0 16px;min-height:45vh}
        h1,h2{color:#038076}
        .box{margin-bottom:32px;overflow-x:auto;background:#fffffff2;padding:28px;border-radius:10px;box-shadow:0 3px 18px #0001}
        body{background:linear-gradient(#f3f7f9d9,#f3f7f9d9),url('/img/campus.jpg') center/cover fixed #eef4f6}
        .split>.hero{color:#fff;background:linear-gradient(#038076dd,#038076dd),url('/img/campus.jpg') center/cover;display:flex;flex-direction:column;justify-content:center}
        .hero h2{color:#fff;font-size:2rem;margin:0}
        .pill{display:inline-block;min-width:260px;padding:10px 32px;border-radius:0 30px 30px 0;font-size:1.2rem;font-weight:700;color:#fff;background:#038076;margin-top:28px}
        .office{text-align:center;font-size:1.1rem;padding:14px}
        body{color:#1f2a2e;background:linear-gradient(#ffffffe6,#ffffffe6),url('/img/campus.jpg') center/cover fixed #ffffff}
        nav{border-bottom:4px solid #038076}
        h3{color:#035f63;margin-bottom:4px}
        small,footer small{color:inherit}
        .btn,button{background:#038076}
        .btn:hover,button:hover{background:#038076}
        .tag{background:#038076}
        .pill,tr:first-child{background:#038076}
        summary{cursor:pointer;font-weight:700;padding:8px 0}
        .brand,.cards div,.split{background-color:#fff}
        .narrow{max-width:420px;margin:auto}
        .split{display:flex;flex-wrap:wrap;box-shadow:0 4px 30px #0002}
        .split>div{flex:1 1 300px;padding:40px}
        .split>.tag{display:flex;flex-direction:column;justify-content:center;text-align:center;font-size:1.5rem}
        .cards{display:flex;flex-wrap:wrap;gap:32px;margin-bottom:32px}
        .cards div{flex:1 1 180px;text-align:center;padding:28px;border-radius:14px;box-shadow:0 4px 24px #0002}
        .cards b{display:block;font-size:2.6rem;color:#038076}
        input:not([type=checkbox]),select{width:100%;padding:11px;margin:4px 0 14px;border:0;border-radius:6px;background:#eaefef}
        button,.btn{background:#038076;color:#fff;border:0;border-radius:6px;padding:10px 20px;cursor:pointer;text-decoration:none}
        table{width:100%;border-collapse:collapse}
        th,td{text-align:left;padding:12px;border:1px solid #038076}
        tr:first-child th{border:0}
        .msg{background:#fff3d6;padding:10px;border-radius:6px}
        footer{text-align:center;padding:28px;margin-top:40px}
            .top,nav,footer,tr:first-child,.pill,.tag{background:linear-gradient(90deg,#08b181,#196abe);color:#fff}
        nav{border-bottom:0}
        nav a,footer a{color:#fff}
        .split>.hero{color:#fff;background:linear-gradient(#08b181dd,#196abedd),url('/img/campus.jpg') center/cover}
        .hero h2{color:#fff}
        """;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 8080), 0);
        server.createContext("/", WebApp::handle);
        server.start();
        System.out.println("Open http://localhost:8080");
    }

    static void handle(HttpExchange x) throws IOException {
        String path = x.getRequestURI().getPath();
        boolean post = x.getRequestMethod().equals("POST");
        String token = token(x);
        User u = token == null ? null : sessions.get(token);
        try (Connection con = DBConnection.getConnection()) {
            Map<String, String> f = post ? form(x) : Map.of();
            if (path.equals("/img/campus.jpg")) {
                var photo = java.nio.file.Path.of("images", "campus.jpg");
                if (!java.nio.file.Files.exists(photo)) { x.sendResponseHeaders(404, -1); x.close(); return; }
                byte[] b = java.nio.file.Files.readAllBytes(photo);
                x.getResponseHeaders().set("Content-Type", "image/jpeg");
                x.sendResponseHeaders(200, b.length);
                x.getResponseBody().write(b);
                x.close();
            } else if (path.equals("/")) {
                StringBuilder h = new StringBuilder("<div class=box><h1>Scholarships for tribal students</h1>"
                    + "<p>This scholarship helps Scheduled Tribe students pay for their studies, from Diploma to PhD. You apply online, an officer verifies your ST certificate, and you can follow your application at every step.</p>"
                    + "<a class=btn href=/register>Register now</a></div>"
                    + "<div class=box><h2>Who can apply?</h2><ul><li>You belong to a Scheduled Tribe and have a valid ST certificate.</li><li>You study a Diploma, UG, PG or PhD course.</li><li>Your marks and family income meet the scheme's limits below.</li></ul></div>"
                    + "<div class=box><h2>How to get it, in four steps</h2><div class=cards><div><b>1</b>Register with your details</div><div><b>2</b>Upload your ST certificate</div><div><b>3</b>Log in and apply</div><div><b>4</b>Check your status</div></div></div>"
                    + "<div class=box><h2>Our scholarship schemes</h2><p>Family income must be within Rs. 2,50,000 a year. Diploma students receive 60% of the UG amount, PG students 1.4 times and PhD students 2.5 times. These are sample figures.</p>"
                    + "<h3>Arts and Humanities Scholarship</h3><p>For students of BA, BFA, languages, history, psychology and sociology. The UG amount is Rs. 15,000, and you need at least 50% marks.</p>"
                    + "<h3>Science Scholarship</h3><p>For students of physics, chemistry, biology, biotechnology and data science. The UG amount is Rs. 20,000, and you need at least 55% marks.</p>"
                    + "<h3>Commerce and Finance Scholarship</h3><p>For students of BCom, accounting, taxation and economics. The UG amount is Rs. 18,000, and you need at least 55% marks.</p>"
                    + "<h3>Management Scholarship</h3><p>For students of BBA, BMS, MBA and PGDM. The UG amount is Rs. 25,000, and you need at least 60% marks.</p>"
                    + "<h3>Engineering and Technology Scholarship</h3><p>For students of BE, BTech, BCA and MCA. The UG amount is Rs. 40,000, and you need at least 60% marks.</p>"
                    + "<h3>Medical and AYUSH Scholarship</h3><p>For students of MBBS, BDS, Siddha, Unani, Naturopathy and other AYUSH courses. The UG amount is Rs. 60,000, and you need at least 65% marks.</p>"
                    + "<h3>Paramedical and Allied Health Scholarship</h3><p>For students of nursing, lab technology, radiology, physiotherapy, optometry and pharmacy. The UG amount is Rs. 30,000, and you need at least 55% marks.</p>"
                    + "<h3>Law Scholarship</h3><p>For students of integrated BA LLB, BBA LLB and LLB. The UG amount is Rs. 28,000, and you need at least 55% marks.</p>"
                    + "<h3>Agriculture Scholarship</h3><p>For students of agriculture, horticulture, forestry, fisheries and veterinary science. The UG amount is Rs. 27,000, and you need at least 55% marks.</p>"
                    + "<h3>Architecture and Design Scholarship</h3><p>For students of BArch, BDes, interior, fashion and product design. The UG amount is Rs. 35,000, and you need at least 60% marks.</p>"
                    + "<h3>Education Scholarship</h3><p>For students of BEd, BPEd and physical education. The UG amount is Rs. 16,000, and you need at least 50% marks.</p>"
                    + "<h3>Hospitality and Media Scholarship</h3><p>For students of hotel management, mass communication, journalism and animation. The UG amount is Rs. 22,000, and you need at least 50% marks.</p>"
                    + "<h3>Vocational and Maritime Scholarship</h3><p>For students of polytechnic diplomas, trades, marine and nautical studies. The UG amount is Rs. 12,000, and you need at least 45% marks.</p>"
                    + "</div>");
                page(x, u, h.toString());
            } else if (path.equals("/schemes")) {
                StringBuilder h = new StringBuilder("<div class=box><h1>Schemes by field of study</h1>"
                    + "<p>Use search to filter, for example Medical or PG. Click a column title to sort.</p>"
                    + "<table><tr><th>Scheme<th>Field<th>Level<th>Minimum marks %<th>Income limit<th>Amount");
                ResultSet rs = query(con, "SELECT scheme_name, stream, course_level, min_marks, max_income, amount FROM schemes");
                while (rs.next()) {
                    h.append("<tr>");
                    for (int i = 1; i <= 6; i++) h.append("<td>").append(esc(rs.getString(i)));
                }
                page(x, u, h.append("</table></div>").toString());
            } else if (path.equals("/about")) {
                page(x, u, "<div class=box><h1>About us</h1><p>The ST Scholarship Portal is a single window for Scheduled Tribe students to find, apply for and follow scholarships and fellowships.</p>"
                    + "<h2>Vision</h2><p>No eligible student should leave studies for lack of money or information.</p>"
                    + "<h2>Mission</h2><ul><li>Show clear eligibility rules before a student applies.</li><li>Replace paper files with online applications.</li><li>Rank applications in a fair and explainable way.</li><li>Keep every applicant informed of status and remarks.</li></ul>"
                    + "<h2>Who can use it</h2><p>Students from Diploma to PhD in thirteen fields of study, and scholarship officers who verify and decide.</p>"
                    + "<h2>Selection process</h2><p>Marks carry 70 points and financial need 30 points. An officer checks the certificate before any approval.</p>"
                    + "<h2>Available across India</h2><p>Students from all states and union territories can register online, and the site can be translated into Indian languages.</p><h2>How scholarships are provided</h2><p>You register, upload your certificate and apply. An officer verifies it, applications are ranked by score and the officer approves or rejects each one. In the planned process, an approved amount goes to the student bank account.</p><h2>Who helps to provide them</h2><p>The model is designed around scholarship officers who verify and decide, colleges that confirm enrolment, government departments that fund tribal welfare schemes, and help desk staff who guide applicants. These are proposed roles for this project, not existing partnerships.</p><h2>Data protection</h2><p>Each student sees only their own records. Certificates are opened only by the administrator.</p></div>");
            } else if (path.equals("/help")) {
                StringBuilder h = new StringBuilder("<div class=box><h1>How to apply</h1><ol><li>Register with personal, parent, education and certificate details.</li>"
                    + "<li>Sign in and check eligible schemes.</li><li>Click Apply.</li><li>Wait for certificate verification.</li><li>Track status and remarks on your dashboard.</li></ol><h2>Common questions</h2>");
                String[][] faq = {{"Who can register?", "Scheduled Tribe students with a valid community certificate."},
                    {"Which documents do I need?", "Your ST certificate to upload. Keep your income certificate and mark sheet ready."},
                    {"Which file types are accepted?", "PDF, JPG or PNG up to 1 MB."},
                    {"Why do I see no schemes?", "Check that your field, level, marks and income meet a scheme's rules."},
                    {"Can I apply twice for one scheme?", "No. Only one application is allowed for each scheme."},
                    {"My certificate was rejected. What now?", "Read the reason on your dashboard and upload a clear copy."},
                    {"Why is my application pending?", "It is waiting for verification or the officer's decision."},
                    {"Is there an application fee?", "No."},
                    {"Does applying guarantee money?", "No. An officer decides after checking eligibility."},
                    {"Who can help me?", "Call the helpline or visit a regional office listed under Contact us."}};
                for (String[] q : faq) h.append("<details><summary>").append(q[0]).append("</summary><p>").append(q[1]).append("</p></details>");
                page(x, u, h.append("</div>").toString());
            } else if (path.equals("/terms")) {
                StringBuilder h = new StringBuilder("<div class=box><h1>Terms and conditions</h1><ol>");
                for (String t : new String[]{"Applicants must belong to a Scheduled Tribe and hold a valid certificate.",
                    "All details given must be true and complete.", "One account is allowed for each student.",
                    "Keep your password private. You are responsible for activity in your account.",
                    "False or altered documents lead to rejection.", "Only one application is allowed for each scheme.",
                    "Family income and marks must match your supporting documents.", "Original documents may be asked for at any stage.",
                    "Applying does not guarantee an award.", "An award may be cancelled if wrong information is found later.",
                    "Scheme rules, amounts and dates may change.", "Personal data is used only to process applications.",
                    "Misuse of the portal may lead to account suspension."}) h.append("<li>").append(t).append("</li>");
                page(x, u, h.append("</ol></div>").toString());
            } else if (path.equals("/contact")) {
                page(x, u, "<div class=box><h1>Contact us</h1><div class=pill>Main Office, Chennai</div><div class=office><b>Main Office</b><br>Address: 3rd Floor, Knowledge Tower, Education Campus, Anna Nagar, Chennai 600000<br>Customer care: 9000000001<br>Email: stscholarshipportal@gmail.com</div><table><tr><th>Section<th>Phone<th>Timing<tr><td>Scholarship Officer<td>9000000001<td>Mon to Sat, 9.30 to 5.30<tr><td>Certificate Verification<td>9000000001<td>Mon to Sat, 10 to 4<tr><td>Student Help Desk<td>9000000001<td>Mon to Sat, 9.30 to 5.30</table><div class=pill>Coimbatore</div><div class=office><b>Regional Scholarship Office</b><br>Address: 12, College Road, Gandhipuram, Coimbatore 641000<br>Customer care: 9000000002<br>Email: coimbatorestscholarshipportal@gmail.com</div><table><tr><th>Section<th>Phone<th>Timing<tr><td>Scholarship Officer<td>9000000002<td>Mon to Sat, 9.30 to 5.30<tr><td>Certificate Verification<td>9000000002<td>Mon to Sat, 10 to 4<tr><td>Student Help Desk<td>9000000002<td>Mon to Sat, 9.30 to 5.30</table><div class=pill>Madurai</div><div class=office><b>Regional Scholarship Office</b><br>Address: 45, Station Road, Sellur, Madurai 625000<br>Customer care: 9000000003<br>Email: maduraistscholarshipportal@gmail.com</div><table><tr><th>Section<th>Phone<th>Timing<tr><td>Scholarship Officer<td>9000000003<td>Mon to Sat, 9.30 to 5.30<tr><td>Certificate Verification<td>9000000003<td>Mon to Sat, 10 to 4<tr><td>Student Help Desk<td>9000000003<td>Mon to Sat, 9.30 to 5.30</table><div class=pill>Trichy</div><div class=office><b>Regional Scholarship Office</b><br>Address: 8, Main Road, Cantonment, Tiruchirappalli 620000<br>Customer care: 9000000004<br>Email: trichystscholarshipportal@gmail.com</div><table><tr><th>Section<th>Phone<th>Timing<tr><td>Scholarship Officer<td>9000000004<td>Mon to Sat, 9.30 to 5.30<tr><td>Certificate Verification<td>9000000004<td>Mon to Sat, 10 to 4<tr><td>Student Help Desk<td>9000000004<td>Mon to Sat, 9.30 to 5.30</table><div class=pill>Salem</div><div class=office><b>Regional Scholarship Office</b><br>Address: 27, Hill View Street, Hasthampatti, Salem 636000<br>Customer care: 9000000005<br>Email: salemstscholarshipportal@gmail.com</div><table><tr><th>Section<th>Phone<th>Timing<tr><td>Scholarship Officer<td>9000000005<td>Mon to Sat, 9.30 to 5.30<tr><td>Certificate Verification<td>9000000005<td>Mon to Sat, 10 to 4<tr><td>Student Help Desk<td>9000000005<td>Mon to Sat, 9.30 to 5.30</table><div class=pill>Nilgiris</div><div class=office><b>Regional Scholarship Office</b><br>Address: 5, Lake Road, Udhagamandalam 643000<br>Customer care: 9000000006<br>Email: nilgirisstscholarshipportal@gmail.com</div><table><tr><th>Section<th>Phone<th>Timing<tr><td>Scholarship Officer<td>9000000006<td>Mon to Sat, 9.30 to 5.30<tr><td>Certificate Verification<td>9000000006<td>Mon to Sat, 10 to 4<tr><td>Student Help Desk<td>9000000006<td>Mon to Sat, 9.30 to 5.30</table></div>");
            } else if (path.equals("/login")) {
                String error = "";
                if (post) {
                    String answer = captchas.remove(f.getOrDefault("cid", ""));
                    if (answer == null || !answer.equalsIgnoreCase(f.getOrDefault("captcha", "").trim())) {
                        error = "<p class=msg>The characters did not match. Try the new image.</p>";
                    } else {
                        ResultSet rs = query(con, "SELECT user_id, role FROM users WHERE username=? AND password=?",
                                f.get("username"), f.get("password"));
                        if (rs.next()) {
                            String t = UUID.randomUUID().toString();
                            sessions.put(t, new User(rs.getInt(1), rs.getString(2)));
                            update(con, "INSERT INTO login_log (user_id) VALUES (?)", rs.getInt(1));
                            x.getResponseHeaders().add("Set-Cookie", "sid=" + t + "; HttpOnly; SameSite=Strict; Path=/");
                            redirect(x, rs.getString(2).equals("ADMIN") ? "/admin" : "/student");
                            return;
                        }
                        error = "<p class=msg>Wrong username or password.</p>";
                    }
                }
                String code = new Random().ints(6, 0, 31)
                    .mapToObj(i -> String.valueOf("ABCDEFGHJKLMNPQRSTUVWXYZ23456789".charAt(i))).reduce("", String::concat);
                String cid = UUID.randomUUID().toString();
                captchas.put(cid, code);
                page(x, u, "<div class=split><div class=hero><h2>Welcome back</h2><p>Your education, supported.</p><p>&#10003; Check eligible schemes<br>&#10003; Apply online<br>&#10003; Track your status</p><small>Helpline 9000000001</small></div>"
                    + "<div><h1>Sign in</h1>" + error + "<form method=post>User ID<input name=username required>"
                    + "Password<input type=password name=password required>"
                    + "Type the characters shown<br><img alt=Captcha src='" + captchaImage(code) + "'> <a href=/login>New image</a><input name=captcha required autocomplete=off>"
                    + "<input type=hidden name=cid value=" + cid + "><button>Submit</button></form></div></div>");
            } else if (path.equals("/register")) {
                String error = "";
                if (post) {
                    try {
                        register(con, f);
                        redirect(x, "/login");
                        return;
                    } catch (SQLException | IllegalArgumentException e) {
                        error = "<p class=msg>Could not register. Check every field and the file. Username and certificate number must be new.</p>";
                    }
                }
                StringBuilder c = new StringBuilder();
                String[] fields = {"Arts and Humanities:BA,BFA,Languages,History,Psychology,Sociology",
                    "Science:BSc Physics,BSc Chemistry,BSc Biology,Biotechnology,Data Science and Mathematics",
                    "Commerce and Finance:BCom,Accounting,Taxation,Economics", "Management:BBA,BMS,MBA,PGDM",
                    "Engineering and Technology:BE,BTech,BCA,MCA", "Medical and AYUSH:MBBS,BDS,BAMS,BHMS,Siddha,Unani,Naturopathy",
                    "Paramedical and Allied Health:Nursing,Medical Lab Technology,Radiology,Physiotherapy,Optometry,Pharmacy",
                    "Law:BA LLB,BBA LLB,LLB", "Agriculture:BSc Agriculture,Horticulture,Forestry,Fisheries,Veterinary Science",
                    "Architecture and Design:BArch,BDes,Interior Design,Fashion Design,Product Design",
                    "Education:BEd,BPEd,Physical Education", "Hospitality and Media:Hotel Management,Mass Communication,Journalism,Animation",
                    "Vocational and Maritime:Polytechnic Diploma,ITI Trade,Marine Engineering,Nautical Science"};
                for (String field : fields) {
                    String name = field.split(":")[0];
                    c.append("<optgroup label='").append(name).append("'>");
                    for (String degree : field.split(":")[1].split(",")) {
                        String level = List.of("MBA", "PGDM", "MCA").contains(degree) ? "PG"
                            : degree.startsWith("Polytechnic") || degree.startsWith("ITI") ? "Diploma" : "UG";
                        c.append("<option value='").append(level).append('|').append(name).append("'>").append(degree);
                    }
                    for (String level : new String[]{"Diploma", "PG", "PHD"})
                        c.append("<option value='").append(level).append('|').append(name).append("'>").append(level).append(" in ").append(name);
                }
                page(x, u, "<div class=box><h1>Student registration</h1>" + error
                    + "<form method=post><h2>Account</h2>Username<input name=username required maxlength=50>"
                    + "Password (8 or more characters with letters and numbers)<input type=password name=password required minlength=8 maxlength=100>"
                    + "Confirm password<input type=password name=confirm required>"
                    + "<h2>Personal details</h2>Full name<input name=name required maxlength=100>"
                    + "Date of birth<input type=date name=dob required>Email<input type=email name=email required>"
                    + "Mobile (10 digits)<input name=mobile required pattern='[6-9][0-9]{9}'>"
                    + "<h2>Address</h2>Address<input name=address required maxlength=200>Pincode<input name=pincode required pattern='[1-9][0-9]{5}'>District<input name=district required maxlength=60>"
                    + "State<select name=state><option>Tamil Nadu<option>" + String.join("<option>", "Andhra Pradesh,Arunachal Pradesh,Assam,Bihar,Chhattisgarh,Goa,Gujarat,Haryana,Himachal Pradesh,Jharkhand,Karnataka,Kerala,Madhya Pradesh,Maharashtra,Manipur,Meghalaya,Mizoram,Nagaland,Odisha,Punjab,Rajasthan,Sikkim,Telangana,Tripura,Uttar Pradesh,Uttarakhand,West Bengal,Andaman and Nicobar Islands,Chandigarh,Dadra and Nagar Haveli and Daman and Diu,Delhi,Jammu and Kashmir,Ladakh,Lakshadweep,Puducherry".split(",")) + "</select>"
                    + "Village or town<input name=place required maxlength=80><h2>Father's details</h2>Father's name<input name=fname required maxlength=100>Father's contact number<input name=fmobile pattern='[6-9][0-9]{9}'>Father's occupation<select name=fjob onchange=\"const i=this.nextElementSibling;i.hidden=this.value!='Other';i.required=!i.hidden\"><option>Agriculture<option>Daily wage work<option>Government job<option>Private job<option>Self-employed<option>Homemaker<option>Not applicable<option>Other</select><input name=fother hidden maxlength=80 placeholder='Enter the occupation'><h2>Mother's details</h2>Mother's name<input name=mname required maxlength=100>Mother's contact number<input name=mmobile pattern='[6-9][0-9]{9}'>Mother's occupation<select name=mjob onchange=\"const i=this.nextElementSibling;i.hidden=this.value!='Other';i.required=!i.hidden\"><option>Agriculture<option>Daily wage work<option>Government job<option>Private job<option>Self-employed<option>Homemaker<option>Not applicable<option>Other</select><input name=mother hidden maxlength=80 placeholder='Enter the occupation'><p>Give at least one parent's number.</p>"
                    + "<h2>Education and income</h2>Course<select name=course>" + c + "</select>"
                    + "Marks given as<select name=marktype><option value=percent>Percentage (0 to 100)<option value=cgpa>CGPA (0 to 10)</select>Your percentage or CGPA<input type=number step=0.01 min=0 max=100 name=marks required>"
                    + "Annual family income<input type=number min=0 name=income required>"
                    + "<h2>ST certificate</h2>Certificate number<input name=certno required minlength=6 maxlength=30>" + UPLOAD
                    + "<p><label><input type=checkbox required> I declare these details are true and accept the terms.</label></p>"
                    + "<button>Register</button></form></div>");
            } else if (path.equals("/upload") && post && u != null && u.role().equals("STUDENT")) {
                try {
                    update(con, "UPDATE students SET cert_no=?, cert_file=?, st_certificate=TRUE, cert_note=NULL WHERE user_id=? AND NOT verified",
                        certNo(f), certFile(f), u.id());
                } catch (IllegalArgumentException | SQLIntegrityConstraintViolationException e) {
                    page(x, u, "<p class=msg>Upload failed. Check the number and file, then <a href=/student>try again</a>.</p>");
                    return;
                }
                redirect(x, "/student");
            } else if (path.equals("/cert") && u != null && u.role().equals("ADMIN")) {
                ResultSet rs = query(con, "SELECT cert_file FROM students WHERE student_id=?",
                    x.getRequestURI().getQuery().substring(3));
                if (!rs.next() || rs.getString(1) == null) { redirect(x, "/admin"); return; }
                String[] parts = rs.getString(1).split("[:;,]");
                byte[] bytes = Base64.getDecoder().decode(parts[3]);
                x.getResponseHeaders().set("Content-Type", parts[1]);
                x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
                x.sendResponseHeaders(200, bytes.length);
                x.getResponseBody().write(bytes);
                x.close();
            } else if (path.equals("/logout")) {
                if (token != null) sessions.remove(token);
                redirect(x, "/");
            } else if (u == null) {
                redirect(x, "/login");
            } else if (path.equals("/student") && u.role().equals("STUDENT")) {
                student(x, con, u);
            } else if (path.equals("/apply") && post && u.role().equals("STUDENT")) {
                try {
                    update(con, "INSERT INTO applications (student_id, scheme_id, applied_on, score) "
                        + "SELECT st.student_id, s.scheme_id, CURDATE(), "
                        + "ROUND(0.7*st.marks_percent + 30*(1 - st.family_income/s.max_income), 2) "
                        + "FROM students st JOIN schemes s ON s.scheme_id=? AND s.course_level=st.course_level AND s.stream=st.stream "
                        + "WHERE st.user_id=? AND st.st_certificate AND st.marks_percent>=s.min_marks "
                        + "AND st.family_income<=s.max_income", f.get("id"), u.id());
                } catch (SQLIntegrityConstraintViolationException alreadyApplied) {
                    // the table below already shows this application
                }
                redirect(x, "/student");
            } else if (path.equals("/admin") && u.role().equals("ADMIN")) {
                admin(x, con, u);
            } else if (path.equals("/status") && post && u.role().equals("ADMIN")) {
                // approval is allowed only after the certificate is verified
                update(con, "UPDATE applications a JOIN students st USING (student_id) SET a.status=?, a.remarks=? "
                    + "WHERE a.application_id=? AND (st.verified OR ?='REJECTED')",
                    f.get("status"), f.get("remarks"), f.get("id"), f.get("status"));
                redirect(x, "/admin");
            } else if (path.equals("/verify") && post && u.role().equals("ADMIN")) {
                update(con, "UPDATE students SET verified=(?='yes'), cert_note=IF(?='yes', NULL, ?) WHERE student_id=? AND cert_file IS NOT NULL",
                    f.get("ok"), f.get("ok"), f.getOrDefault("note", "").isBlank() ? "Certificate not accepted" : f.get("note"), f.get("id"));
                update(con, "UPDATE students SET verified=FALSE WHERE student_id=? AND NOT EXISTS(SELECT 1 FROM govt_registry g "
                    + "WHERE g.cert_no=students.cert_no AND g.dob=students.dob AND g.holder_name=students.full_name)", f.get("id"));
                redirect(x, "/admin");
            } else if (path.equals("/report") && u.role().equals("ADMIN")) {
                StringBuilder h = new StringBuilder("<div class=box><h1>Registrations and logins by place</h1><table><tr><th>State<th>District<th>Village or town<th>Registrations<th>Student logins");
                ResultSet rs = query(con, "SELECT st.state, st.district, st.place, COUNT(DISTINCT st.student_id), COUNT(l.log_id) FROM students st "
                    + "LEFT JOIN login_log l ON l.user_id=st.user_id GROUP BY st.state, st.district, st.place");
                while (rs.next()) {
                    h.append("<tr>");
                    for (int i = 1; i <= 5; i++) h.append("<td>").append(esc(Objects.toString(rs.getString(i), "-")));
                }
                h.append("</table></div><div class=box><h2>Recent logins</h2><table><tr><th>User ID<th>Time");
                rs = query(con, "SELECT us.username, l.login_at FROM login_log l JOIN users us USING (user_id) ORDER BY l.login_at DESC LIMIT 50");
                while (rs.next()) h.append("<tr><td>").append(esc(rs.getString(1))).append("<td>").append(rs.getString(2));
                page(x, u, h.append("</table></div>").toString());
            } else if (path.equals("/scheme") && post && u.role().equals("ADMIN")) {
                update(con, "INSERT INTO schemes (scheme_name, course_level, min_marks, max_income, amount, stream) VALUES (?,?,?,?,?,?)",
                    f.get("name"), f.get("level"), f.get("marks"), f.get("income"), f.get("amount"), f.get("stream"));
                redirect(x, "/admin");
            } else {
                redirect(x, "/");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            page(x, u, "<p class=msg>Database error. Check the console.</p>");
        }
    }

    static void student(HttpExchange x, Connection con, User u) throws SQLException, IOException {
        ResultSet me = query(con, "SELECT verified, cert_note, cert_file IS NOT NULL FROM students WHERE user_id=?", u.id());
        me.next();
        boolean ok = me.getBoolean(1), sent = me.getBoolean(3);
        String note = me.getString(2);
        String cert = ok ? "<div class=box><b>Certificate: verified</b></div>"
            : sent && note == null ? "<div class=box><b>Certificate: waiting for verification</b></div>"
            : "<div class=box><h2>Upload your ST certificate</h2><p class=msg>" + esc(Objects.toString(note, "No certificate on file"))
              + "</p><form method=post action=/upload>Certificate number<input name=certno required minlength=6 maxlength=30>"
              + UPLOAD + "<button>Upload</button></form></div>";
        StringBuilder h = new StringBuilder(cert + "<div class=box><h1>Schemes you can apply for</h1><table><tr><th>Scheme<th>Amount<th>");
        ResultSet rs = query(con, "SELECT s.scheme_id, s.scheme_name, s.amount FROM schemes s JOIN students st "
            + "ON st.course_level=s.course_level AND st.stream=s.stream WHERE st.user_id=? AND st.st_certificate "
            + "AND st.marks_percent>=s.min_marks AND st.family_income<=s.max_income ORDER BY s.amount DESC", u.id());
        while (rs.next()) {
            h.append("<tr><td>").append(esc(rs.getString(2))).append("<td>&#8377;").append(rs.getString(3))
             .append("<td><form method=post action=/apply><input type=hidden name=id value=")
             .append(rs.getInt(1)).append("><button>Apply</button></form>");
        }
        h.append("</table></div><div class=box><h2>My applications</h2><table><tr><th>Scheme<th>Status<th>Applied on<th>Remarks");
        rs = query(con, "SELECT s.scheme_name, a.status, a.applied_on, a.remarks FROM applications a JOIN schemes s USING (scheme_id) "
            + "JOIN students st USING (student_id) WHERE st.user_id=?", u.id());
        while (rs.next()) {
            h.append("<tr><td>").append(esc(rs.getString(1))).append("<td>").append(rs.getString(2))
             .append("<td>").append(rs.getString(3))
             .append("<td>").append(esc(Objects.toString(rs.getString(4), "")));
        }
        page(x, u, h.append("</table></div>").toString());
    }

    static void admin(HttpExchange x, Connection con, User u) throws SQLException, IOException {
        ResultSet rs = query(con, "SELECT COUNT(*), COALESCE(SUM(status='PENDING'),0), "
            + "COALESCE(SUM(status='APPROVED'),0), COALESCE(SUM(status='REJECTED'),0) FROM applications");
        rs.next();
        StringBuilder h = new StringBuilder("<div class=box><h2>Summary</h2><p>Total: " + rs.getInt(1)
            + " | Pending: " + rs.getInt(2) + " | Approved: " + rs.getInt(3) + " | Rejected: " + rs.getInt(4) + "</p></div>");

        h.append("<div class=box><h2>Certificates to verify</h2><p><a href=/report>Registration and login report</a> | <a target=_blank href=https://tnedistrict.tn.gov.in/tneda/VerifyCerti.xhtml>Check on the Tamil Nadu e-District site</a>. A certificate can be verified only if it matches the demo registry. Open each file. Match the name and number, and confirm "
            + "it with the issuing authority's records before accepting.</p><table><tr><th>Name<th>Date of birth<th>Number<th>File<th>Decision");
        rs = query(con, "SELECT student_id, full_name, dob, cert_no, CONCAT_WS(', ', address, district, state), CONCAT_WS(', ', 'Father', father_name, father_mobile, father_job, 'Mother', mother_name, mother_mobile, mother_job), IF(EXISTS(SELECT 1 FROM govt_registry g WHERE g.cert_no=students.cert_no AND g.dob=students.dob AND g.holder_name=students.full_name), 'MATCH', 'NO MATCH') FROM students WHERE cert_file IS NOT NULL AND NOT verified AND cert_note IS NULL");
        while (rs.next()) {
            h.append("<tr><td>").append(esc(rs.getString(2))).append("<br><small>").append(esc(rs.getString(5))).append("<br>")
             .append(esc(rs.getString(6))).append("<br><b>Registry: ").append(rs.getString(7)).append("</b></small><td>").append(rs.getString(3))
             .append("<td>").append(esc(rs.getString(4)))
             .append("<td><a target=_blank href=/cert?id=").append(rs.getInt(1)).append(">View</a>")
             .append("<td><form method=post action=/verify><input type=hidden name=id value=").append(rs.getInt(1))
             .append("><input name=note maxlength=200 placeholder='Reason if rejecting'>")
             .append("<button name=ok value=yes>Verify</button> <button name=ok value=no>Reject</button></form>");
        }

        h.append("</table></div><div class=box><h2>Applications by priority score</h2>"
            + "<p>Only verified students can be approved.</p><table>"
            + "<tr><th>Student<th>Verified<th>Scheme<th>Score<th>Status<th>Decision");
        rs = query(con, "SELECT a.application_id, st.full_name, st.verified, s.scheme_name, a.score, a.status "
            + "FROM applications a JOIN students st USING (student_id) JOIN schemes s USING (scheme_id) "
            + "ORDER BY a.score DESC, a.applied_on");
        while (rs.next()) {
            h.append("<tr><td>").append(esc(rs.getString(2))).append("<td>").append(rs.getBoolean(3) ? "Yes" : "No")
             .append("<td>").append(esc(rs.getString(4))).append("<td>").append(rs.getString(5))
             .append("<td>").append(rs.getString(6))
             .append("<td><form method=post action=/status><input type=hidden name=id value=")
             .append(rs.getInt(1)).append("><input name=remarks maxlength=200 placeholder=Remarks>")
             .append("<button name=status value=APPROVED>Approve</button> ")
             .append("<button name=status value=REJECTED>Reject</button></form>");
        }

        h.append("</table></div><div class=box><h2>Add a scheme</h2><form method=post action=/scheme>"
            + "Name<input name=name required maxlength=100>"
            + "Level<select name=level><option>Diploma<option>UG<option>PG<option>PHD</select>"
            + "Field<select name=stream><option>Arts and Humanities<option>Science<option>Commerce and Finance<option>Management<option>Engineering and Technology<option>Medical and AYUSH<option>Paramedical and Allied Health<option>Law<option>Agriculture<option>Architecture and Design<option>Education<option>Hospitality and Media<option>Vocational and Maritime</select>"
            + "Minimum marks %<input type=number step=0.01 min=0 max=100 name=marks required>"
            + "Income limit<input type=number min=1 name=income required>"
            + "Amount<input type=number min=1 name=amount required>"
            + "<button>Add scheme</button></form></div>");
        page(x, u, h.toString());
    }

    static String job(Map<String, String> f, String who) {
        String job = f.getOrDefault(who + "job", "");
        return job.equals("Other") ? f.getOrDefault(who + "other", "") : job;
    }

    static String certNo(Map<String, String> f) {
        String n = f.getOrDefault("certno", "").trim().toUpperCase();
        if (!n.matches("[A-Z0-9/-]{6,30}")) throw new IllegalArgumentException();
        return n;
    }

    // Checks the real content of the file, not only its name
    static String certFile(Map<String, String> f) {
        String data = f.getOrDefault("file", "");
        String[] parts = data.split("[:;,]");
        if (parts.length != 4) throw new IllegalArgumentException();
        byte[] b = Base64.getDecoder().decode(parts[3]);
        String start = new String(b, 0, Math.min(b.length, 4), StandardCharsets.ISO_8859_1);
        boolean real = parts[1].equals("application/pdf") && start.equals("%PDF")
            || parts[1].equals("image/png") && start.endsWith("PNG")
            || parts[1].equals("image/jpeg") && start.startsWith("\u00FF\u00D8");
        if (!real || b.length > 1048576) throw new IllegalArgumentException();
        return data;
    }

    static void register(Connection con, Map<String, String> f) throws SQLException {
        String pin = f.getOrDefault("pincode", ""), cgpa = null;
        if (!pin.matches("[1-9][0-9]{5}")) throw new IllegalArgumentException();
        if ("cgpa".equals(f.get("marktype"))) {
            double value = Double.parseDouble(f.getOrDefault("marks", ""));
            if (!(value >= 0 && value <= 10)) throw new IllegalArgumentException();
            cgpa = f.get("marks");
            f.put("marks", String.valueOf(Math.round(value * 950) / 100.0)); // percentage = CGPA x 9.5
        }
        double marks = Double.parseDouble(f.getOrDefault("marks", ""));
        double income = Double.parseDouble(f.getOrDefault("income", ""));
        String password = f.getOrDefault("password", "");
        String[] course = f.getOrDefault("course", "").split("[|]");
        java.sql.Date dob = java.sql.Date.valueOf(f.getOrDefault("dob", ""));
        if (!(marks >= 0 && marks <= 100 && income >= 0) || course.length != 2
                || password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*[0-9].*")
                || !password.equals(f.get("confirm")) || !f.getOrDefault("mobile", "").matches("[6-9][0-9]{9}")
                || !dob.toLocalDate().isBefore(java.time.LocalDate.now()))
            throw new IllegalArgumentException();
        String fm = f.getOrDefault("fmobile", ""), mm = f.getOrDefault("mmobile", "");
        for (String key : new String[]{"address", "district", "place", "fname", "mname"})
            if (f.getOrDefault(key, "").isBlank()) throw new IllegalArgumentException();
        if ((fm + mm).isEmpty() || !fm.matches("([6-9][0-9]{9})?") || !mm.matches("([6-9][0-9]{9})?"))
            throw new IllegalArgumentException();
        String number = certNo(f), file = certFile(f);
        con.setAutoCommit(false); // closing without commit discards both inserts
        update(con, "INSERT INTO users (username, password, role) VALUES (?,?,'STUDENT')", f.get("username"), password);
        update(con, "INSERT INTO students (user_id, full_name, course_level, stream, marks_percent, family_income, "
                + "st_certificate, email, mobile, dob, cert_no, cert_file) VALUES (LAST_INSERT_ID(),?,?,?,?,?,TRUE,?,?,?,?,?)",
                f.get("name"), course[0], course[1], marks, income, f.get("email"), f.get("mobile"), dob, number, file);
        update(con, "UPDATE students SET address=?, district=?, state=?, place=?, father_name=?, father_mobile=?, father_job=?, "
                + "mother_name=?, mother_mobile=?, mother_job=? WHERE cert_no=?",
                f.get("address"), f.get("district"), f.get("state"), f.get("place"), f.get("fname"), fm, job(f, "f"),
                f.get("mname"), mm, job(f, "m"), number);
        update(con, "UPDATE students SET pincode=?, cgpa=? WHERE cert_no=?", pin, cgpa, number);
        con.commit();
    }

    static PreparedStatement prepare(Connection con, String sql, Object... values) throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
        return ps;
    }

    static ResultSet query(Connection con, String sql, Object... values) throws SQLException {
        return prepare(con, sql, values).executeQuery();
    }

    static void update(Connection con, String sql, Object... values) throws SQLException {
        prepare(con, sql, values).executeUpdate();
    }

    static Map<String, String> form(HttpExchange x) throws IOException {
        Map<String, String> map = new HashMap<>();
        String body = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) map.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    static String token(HttpExchange x) {
        String cookies = x.getRequestHeaders().getFirst("Cookie");
        if (cookies != null)
            for (String c : cookies.split("; "))
                if (c.startsWith("sid=")) return c.substring(4);
        return null;
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static void redirect(HttpExchange x, String to) throws IOException {
        x.getResponseHeaders().set("Location", to);
        x.sendResponseHeaders(303, -1);
        x.close();
    }

    static final String LOGO = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100' width='72' height='72' "
        + "role='img' aria-label='ST Scholarship Portal logo'><circle cx='50' cy='50' r='48' fill='#038076'/>"
        + "<path d='M18 62Q34 54 50 66Q66 54 82 62V78Q66 70 50 82Q34 70 18 78Z' fill='#fff'/>"
        + "<path d='M50 62V36' stroke='#fff' stroke-width='5'/>"
        + "<path d='M50 44Q27 45 27 23Q50 22 50 44Z' fill='#7fbf95'/>"
        + "<path d='M50 36Q73 37 73 15Q50 14 50 36Z' fill='#f2b632'/></svg>";

    static String captchaImage(String code) throws IOException {
        var img = new java.awt.image.BufferedImage(200, 60, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        var r = new Random();
        g.setColor(new java.awt.Color(235, 242, 246));
        g.fillRect(0, 0, 200, 60);
        g.setColor(new java.awt.Color(140, 170, 190));
        for (int i = 0; i < 12; i++) g.drawLine(r.nextInt(200), r.nextInt(60), r.nextInt(200), r.nextInt(60));
        g.setFont(new java.awt.Font("Serif", java.awt.Font.BOLD, 32));
        g.setColor(new java.awt.Color(3, 80, 90));
        for (int i = 0; i < code.length(); i++) g.drawString(code.substring(i, i + 1), 14 + i * 30, 34 + r.nextInt(16));
        g.dispose();
        var out = new ByteArrayOutputStream();
        javax.imageio.ImageIO.write(img, "png", out);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
    }

    static void page(HttpExchange x, User u, String content) throws IOException {
        String account = u == null ? "<a href=/register>Register</a><a href=/login>Login</a>"
            : "<a href=" + (u.role().equals("ADMIN") ? "/admin" : "/student") + ">Dashboard</a><a href=/logout>Log out</a>";
        byte[] out = ("<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width'>"
            + "<title>ST Scholarship Portal</title><style>" + CSS + "</style>"
            + "<div class=top><button class=notranslate onclick=\"document.cookie='googtrans=;expires=Thu, 01 Jan 1970 00:00:00 GMT;path=/';location.reload()\">English</button> <span id=lang>Other languages: </span></div>"
            + "<div class=brand>" + LOGO + "<div>ST Scholarship Portal<small>Scholarship and Fellowship Management System</small></div></div>"
            + "<nav><a href=/>Home</a><a href=/schemes>Schemes</a>" + account + "<a href=/help>How to apply</a><a href=/terms>Terms</a><a href=/about>About us</a><a href=/contact>Contact us</a></nav>"
            + "<div class=news><div class=tag>Announcements</div><marquee onmouseover=this.stop() onmouseout=this.start()>"
            + "Applications for 2026-27 are open &#9670; Upload a clear ST certificate for faster verification &#9670; Check your dashboard for officer remarks "
            + "&#9670; Never share your password &#9670; Helpline 9000000001</marquee></div>"
            + "<main>" + content + "</main><footer><h3>ST Scholarship Portal</h3><p>Toll-free helpline: 9000000001 | stscholarshipportal@gmail.com<br>"
            + "Scholarship Cell, 3rd Floor, Knowledge Tower, Education Campus, Chennai 600000<br>Monday to Saturday, 9.30 am to 5.30 pm</p>"
            + "<small>Demonstration project with sample contact details</small></footer>")
            .concat(SCRIPT).getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        x.sendResponseHeaders(200, out.length);
        x.getResponseBody().write(out);
        x.close();
    }
}