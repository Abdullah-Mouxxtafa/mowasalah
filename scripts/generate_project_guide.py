# -*- coding: utf-8 -*-
"""Arabic graduation guide. Shaping uses the Cairo font's own OpenType tables."""

from pathlib import Path

from fpdf import FPDF
from fpdf.fonts import FontFace

ROOT = Path(__file__).resolve().parents[1]
FONT_REG = ROOT / "scripts" / "fonts" / "Cairo-Regular.ttf"
FONT_BOLD = ROOT / "scripts" / "fonts" / "Cairo-Bold.ttf"
OUT = ROOT / "Mowasalah_Project_Guide.pdf"
BLUE = (24, 63, 189)


class Guide(FPDF):
    def header(self):
        self.set_fill_color(*BLUE)
        self.rect(0, 0, 210, 14, "F")
        self.set_text_color(255, 255, 255)
        self.set_font("Cairo", "B", 11)
        self.set_xy(12, 3.5)
        self.cell(186, 7, "مواصلة — دليل شرح مشروع التخرج", align="R")
        self.set_text_color(30, 34, 42)
        self.set_y(20)

    def footer(self):
        self.set_y(-12)
        self.set_font("Cairo", "", 8)
        self.set_text_color(90, 96, 108)
        self.cell(0, 6, "للمراجعة قبل لجنة المناقشة — الشرح من كود المشروع الفعلي", align="R")


def paragraph(pdf: Guide, text: str, size=12, bold=False, gap=2):
    pdf.set_x(pdf.l_margin)
    pdf.set_font("Cairo", "B" if bold else "", size)
    pdf.set_text_color(30, 34, 42)
    pdf.multi_cell(pdf.epw, size * 0.72, text, align="R", new_x="LMARGIN", new_y="NEXT")
    pdf.ln(gap)


def heading(pdf: Guide, text: str):
    pdf.ln(2)
    pdf.set_x(pdf.l_margin)
    pdf.set_fill_color(*BLUE)
    pdf.set_text_color(255, 255, 255)
    pdf.set_font("Cairo", "B", 14)
    pdf.cell(pdf.epw, 10, text, align="R", fill=True, new_x="LMARGIN", new_y="NEXT")
    pdf.ln(3)
    pdf.set_text_color(30, 34, 42)


def subhead(pdf: Guide, text: str):
    pdf.ln(1)
    pdf.set_x(pdf.l_margin)
    pdf.set_text_color(*BLUE)
    pdf.set_font("Cairo", "B", 13)
    pdf.multi_cell(pdf.epw, 8, text, align="R", new_x="LMARGIN", new_y="NEXT")
    pdf.set_draw_color(*BLUE)
    y = pdf.get_y()
    pdf.line(pdf.l_margin, y, pdf.l_margin + pdf.epw, y)
    pdf.ln(3)
    pdf.set_text_color(30, 34, 42)


def bullet(pdf: Guide, text: str):
    paragraph(pdf, "• " + text, size=11.5, gap=1)


def note(pdf: Guide, text: str):
    pdf.set_fill_color(236, 240, 252)
    pdf.set_x(pdf.l_margin)
    pdf.set_font("Cairo", "", 11)
    pdf.set_text_color(30, 34, 42)
    pdf.multi_cell(pdf.epw, 7.5, text, align="R", fill=True, new_x="LMARGIN", new_y="NEXT")
    pdf.ln(2)


def table(pdf: Guide, headers: list[str], rows: list[list[str]], widths: tuple[float, float]):
    with pdf.table(
        width=pdf.epw,
        col_widths=widths,
        text_align="RIGHT",
        line_height=7,
        headings_style=FontFace(family="Cairo", emphasis="BOLD", size_pt=10, color=(255, 255, 255), fill_color=BLUE),
        cell_fill_color=(255, 255, 255),
        cell_fill_mode="ROWS",
        borders_layout="ALL",
    ) as grid:
        pdf.set_font("Cairo", "B", 10)
        pdf.set_fill_color(*BLUE)
        pdf.set_text_color(255, 255, 255)
        head = grid.row()
        for item in headers:
            head.cell(item, align="R")
        pdf.set_font("Cairo", "", 10)
        pdf.set_text_color(30, 34, 42)
        for index, row in enumerate(rows):
            pdf.set_fill_color(255, 255, 255) if index % 2 == 0 else pdf.set_fill_color(243, 246, 252)
            line = grid.row()
            for item in row:
                line.cell(item, align="R")
    pdf.ln(3)


def build():
    pdf = Guide()
    pdf.set_auto_page_break(True, margin=16)
    pdf.add_font("Cairo", "", str(FONT_REG))
    pdf.add_font("Cairo", "B", str(FONT_BOLD))
    pdf.set_text_shaping(True, direction="rtl")
    pdf.add_page()

    heading(pdf, "مواصلة — شرح المشروع قبل المناقشة")
    paragraph(pdf, "الشرح ده مكتوب لطالب سنة رابعة هيقف قدام اللجنة. الكلام من ملفات المشروع نفسها، مش شرح عام عن أندرويد. مواصلة تطبيق ميكروباص: السائق يبدأ رحلة، والراكب يمسح رمز المقعد ويدفع 5 جنيه من محفظة تجريبية.")
    note(pdf, "قول الجملة دي في أول دقيقة: الدفع تجريبي. مفيش بنك، ومفيش فودافون كاش حقيقي. الأسماء دي عرض فقط. الأجرة ثابتة 5 جنيه لكل جلسة على المقعد، والسائق مش بيغيرها.")

    subhead(pdf, "1) الصورة الكبيرة")
    paragraph(pdf, "التطبيق أندرويد أصلي. الحزمة com.mowasalah.app. أقل إصدار أندرويد 8، والواجهة عربي من اليمين للشمال لأن MowasalahApp بيفرض اللغة ar. الشاشات مكتوبة بـ Jetpack Compose مش XML.")
    paragraph(pdf, "Kotlin لغة البرمجة، زي القلم اللي اتكتب بيه كل الملفات. Compose طريقة رسم الشاشة بالكود: بتوصف الزرار والنص، والأندرويد يرسمهم. XML طريقة أقدم كانت بتفصل الشكل في ملف لوحده.")

    subhead(pdf, "المكتبات ووظيفة كل واحدة")
    paragraph(pdf, "الأرقام من gradle/libs.versions.toml والاعتمادات من app/build.gradle.kts.")
    table(
        pdf,
        ["وظيفتها بمثال بسيط", "المكتبة"],
        [
            ["لغة كتابة البرنامج كله.", "Kotlin 2.2.21"],
            ["يرسم الشاشات بالكود بدل ملفات XML.", "Jetpack Compose"],
            ["شكل الأزرار والخطوط الموحد.", "Material 3"],
            ["التنقل بين الرئيسية والمسح والدفع والمقاعد.", "Navigation 2.9.8"],
            ["مخ الشاشة. لو الشاشة اتقفلت، الحالة متضيعش.", "ViewModel"],
            ["شغل النت من غير تجميد. زي الجرسون ياخد الطلب ويرجع.", "Coroutines"],
            ["دخول بالإيميل وكلمة السر. كلمة السر مش في قاعدة البيانات.", "Firebase Auth"],
            ["قاعدة البيانات: حسابات ورحلات ومقاعد ومدفوعات.", "Cloud Firestore"],
            ["تشغيل كاميرا التليفون عند المسح.", "CameraX"],
            ["يقرأ رمز QR. مش بيرسم الرمز.", "ML Kit"],
            ["يرسم رمز المقعد عشان السائق يطبعه.", "ZXing"],
            ["يحفظ اختيار قفل البصمة على التليفون.", "DataStore"],
            ["يفتح التطبيق بالبصمة لو المستخدم فعّلها.", "Biometric"],
            ["طباعة ملف الرموز، وشاشة الشعار أول الفتح.", "Print / Splash"],
            ["اختبارات صغيرة لشكل الرمز وعدد المقاعد 14.", "JUnit"],
        ],
        (140, 50),
    )

    subhead(pdf, "المعمارية: أربعة أقسام زي شركة")
    paragraph(pdf, "النمط اسمه MVVM. Model البيانات والقواعد. View الشاشة. ViewModel الوسيط اللي الشاشة تكلمه.")
    bullet(pdf, "domain: مدير القواعد. مفيش فيه زرار ولا فايربيس. فيه الأدوار، حالات المقعد، الأجرة 5 جنيه، ترتيب الـ 14 مقعد، ونص الـ QR.")
    bullet(pdf, "data: الموظف اللي يكلم السيرفر. يحوّل وثائق Firestore لكائنات، ويعمل معاملات الحجز والدفع.")
    bullet(pdf, "ui: الواجهة. تعرض الحالة وتنادي الأوامر، ومش بتحسب الأجرة لوحدها.")
    bullet(pdf, "di: الاستقبال. AppContainer يجهز Auth و Firestore ويربطهم بالمستودعات مرة واحدة.")
    paragraph(pdf, "Repository واجهة في domain وتنفيذها في data. الشاشة تقول احجز، ومتعرفش شكل الوثيقة. StateFlow خرطوم حالة: لما الرصيد يتغير، الشاشة تتحدث لوحدها، زي لوحة المحطة. Coroutine شغل مؤجل داخل viewModelScope.launch. من غيره الشاشة تقف لحد ما السيرفر يرد.")

    subhead(pdf, "2) أول ما التطبيق يفتح")
    paragraph(pdf, "أول كلاس أندرويد ينشئه هو MowasalahApp، قبل أي شاشة. يجرب FirebaseApp.initializeApp. لو google-services.json ناقص، firebaseReady تبقى false، وAppRoot تعرض شاشة إعداد ومكملش.")
    paragraph(pdf, "بعدها MainActivity تحط شاشة البداية الزرقا، ثم ترسم AppRoot. AppRoot يسأل AuthViewModel عن البوابة Gate. البوابة زي بوابة مول، والحالات المسموحة مقفولة:")
    bullet(pdf, "Loading: الشعار أو بيانات الحساب لسه بتحمل.")
    bullet(pdf, "SignedOut: مفيش مستخدم داخل. تظهر شاشات الدخول وإنشاء الحساب.")
    bullet(pdf, "MissingProfile: الدخول موجود بس وثيقة users مش موجودة.")
    bullet(pdf, "Passenger: الدور passenger. التبويبات رئيسية ومسح وسجل وحساب.")
    bullet(pdf, "Driver: سائق وموافق عليه approved. رئيسية ومقاعد وتقارير وحساب.")
    bullet(pdf, "DriverPending: سائق pending. يشوف رسالة انتظار، ومش بيبدأ رحلة، ومش بيوافق على نفسه.")
    bullet(pdf, "DriverRejected: السائق مرفوض.")
    paragraph(pdf, "القرار يستنى حوالي 1.6 ثانية للشعار، ويسمع رقم المستخدم من Firebase Auth. لو مفيش رقم فالحالة SignedOut. لو فيه رقم، يسمع وثيقة المستخدم. الدور و approvalStatus يختاروا البوابة. لو البصمة متفعّلة، يظهر قفل قبل الشاشات.")
    note(pdf, "ViewModel عايش حتى لو الشاشة اترسمت من جديد. زي موظف الاستقبال اللي فاكر اسمك لو الباب اتقفل ثانية.")

    subhead(pdf, "إنشاء الحساب وتسجيل الدخول")
    paragraph(pdf, "من AuthRepositoryImpl.signUp. أولاً createUserWithEmailAndPassword يعمل هوية الدخول فقط. ثانياً تتكتب وثيقة users بنفس المعرف: الاسم والإيميل والتليفون والدور. الراكب رصيده الابتدائي 150 ومفيش approvalStatus. السائق رصيده 0 وحالته pending، وتتعمل وثيقة vehicles بكود العربية واللوحة والخط و14 مقعد. لو كتابة Firestore فشلت، حساب Auth يتحذف عشان ميبقاش دخول من غير ملف.")
    paragraph(pdf, "تسجيل الدخول signIn يأكد الإيميل وكلمة السر بس. بعد النجاح البوابة تسمع الوثيقة وتقرر راكب ولا سائق. كلمة السر عمرها ما تتكتب في Firestore.")

    subhead(pdf, "3) الرحلة والكاميرا والـ 14 مقعد")
    paragraph(pdf, "شاشات الراكب في ui/passenger: PassengerScreens للرئيسية والسجل والحساب، وScanAndPayment للكاميرا والدفع، وPassengerModels لعقل الشاشات. شاشات السائق في ui/driver: DriverScreens و DriverModels. التوزيع في AppRoot داخل PassengerGraph و DriverGraph.")
    paragraph(pdf, "ترتيب المقاعد في domain/Models.kt داخل Microbus. المقعد 1 و2 جنب علامة السائق. وراهم أربع صفوف: من 3 إلى 5، ثم 6 إلى 8، ثم 9 إلى 11، ثم 12 إلى 14. السائق مش مقعد راكب. الرمادي متاح، والأحمر متمسح ولم يُدفع، والأخضر مدفوع.")

    subhead(pdf, "السائق يبدأ الرحلة")
    paragraph(pdf, "الدالة startTrip في RideRepositoryImpl معاملة Firestore. المعاملة يعني يا كل الخطوات تتحفظ يا ولا خطوة، زي تحويل بنكي مينفعش الفلوس تخرج وما تدخلش.")
    bullet(pdf, "يتأكد إن الدور سائق والموافقة approved.")
    bullet(pdf, "العربية بتاعته، ومفيش رحلة نشطة تانية لنفس السائق أو العربية.")
    bullet(pdf, "ينشئ trips حالتها active وفيها 14 مقعد رمادي، وينسخ الأجرة للعرض.")
    bullet(pdf, "يكتب activeTripId على العربية وعلى حساب السائق، و activeKey عشان رحلة واحدة بس.")
    paragraph(pdf, "رمز المقعد في QrCodec نصه: mowasalah:v1 ثم معرف العربية ثم رقم المقعد. الرمز للمقعد مش للراكب، عشان ورقة الطباعة تفضل شغالة كل الرحلات. ZXing يرسم الرمز، و SeatQrPdf يجمعهم في ملف وتحت كل رمز رقمه.")

    subhead(pdf, "الراكب يمسح ويدفع")
    paragraph(pdf, "ScanScreen يشغل CameraX. كل إطار يروح لـ ML Kit. أول نص مفهوم يروح لـ ScanViewModel.onCode ثم rides.claim.")
    bullet(pdf, "يفك الرمز. أي نص مش بادئ بـ mowasalah:v1 أو مقعد خارج 1 إلى 14 يترفض.")
    bullet(pdf, "الحساب لازم يكون راكب، والعربية لازم عليها رحلة نشطة.")
    bullet(pdf, "لو المقعد رمادي، ينشئ rideSessions بحالة pending_payment ويحوّل المقعد لأحمر.")
    bullet(pdf, "لو نفس الراكب ماسح نفس المقعد ولسه ما دفعش، يرجّعه لشاشة الدفع.")
    bullet(pdf, "لو المقعد لراكب تاني، الرسالة إن المقعد مشغول.")
    bullet(pdf, "الراكب يقدر يحجز أكتر من مقعد. كل مقعد جلسة وأجرة 5 جنيه. المقعد الواحد لراكب واحد في نفس الوقت.")
    paragraph(pdf, "الدفع pay على خطوتين. الأولى تخصم الأجرة من المحفظة وتكتب payments بنفس معرف الجلسة وحالة success. لو الرصيد أقل، الدفع يفشل والمقعد يفضل أحمر. التانية تحدّث الجلسة إلى paid والمقعد إلى occupied يعني أخضر. لو الخطوة التانية اتقطعت، إعادة المحاولة تكمل المقعد من غير خصم تاني لأن chargedSessionId متسجل على المستخدم.")
    paragraph(pdf, "السائق من الخريطة يلغي الأحمر فيرجع رمادي وده مش دفع ناجح، أو يسجل نزول الأخضر. إنهاء الرحلة يعلّم المدفوع exited وغير المدفوع cancelled، ويصفّر المقاعد، ويقفل الرحلة النشطة.")

    subhead(pdf, "4) شكل البيانات في Firestore")
    table(
        pdf,
        ["ماذا تحفظ", "المجموعة"],
        [
            ["الاسم والدور والموافقة والرصيد، ورحلة السائق النشطة.", "users / uid"],
            ["كود العربية واللوحة والخط والسائق وعدد 14 والرحلة الحالية.", "vehicles"],
            ["رحلة نشطة أو منتهية، خريطة المقاعد، والأجرة المعروضة.", "trips"],
            ["راكب ومقعد ورحلة وحالة الانتظار أو الدفع أو النزول أو الإلغاء.", "rideSessions"],
            ["نفس معرف الجلسة. المبلغ والنجاح أو الفشل والرصيد بعد الخصم.", "payments"],
            ["آخر مطالبة للراكب. الحجز الفعلي في الجلسة والمقعد.", "activeClaims"],
            ["الأجرة والرصيد الابتدائي والشحن. العميل يقرأ فقط.", "settings/app"],
        ],
        (142, 48),
    )

    subhead(pdf, "قواعد الأمان firestore.rules")
    paragraph(pdf, "الملف حارس على السيرفر. حتى لو حد عدّل التطبيق، الطلب يترفض لو مخالف. لازم القواعد المنشورة في لوحة Firebase هي نفس الملف، لأن وجود الملف على الكمبيوتر لوحده مش بيغيّر السيرفر.")
    bullet(pdf, "كتابة settings ممنوعة. خصم المحفظة وإنشاء الدفعة لازم المبلغ يساوي الأجرة. sameMoney عشان 5 و 5.0 ميتقارنوش غلط.")
    bullet(pdf, "تحديث المستخدم ممنوع يغيّر الدور أو approvalStatus أو الإيميل. السائق المستني مش هيوافق على نفسه.")
    bullet(pdf, "الراكب يغيّر مقعد واحد في رحلة نشطة: من متاح إلى انتظار وهو صاحب المقعد، أو من انتظار إلى مشغول لنفس الشخص. باقي المقاعد تفضل زي ما هي.")
    bullet(pdf, "الجلسة تنشأ pending_payment لصاحبها. تحويلها لمدفوع لازم يكون هو صاحبها والمبلغ هو الأجرة. السائق الموافق عليه بس يعلّم نزول أو إلغاء.")
    bullet(pdf, "الدفعة ينشئها الراكب بمبلغ الأجرة ومفيش حذف. قراءة رحلة مغلقة مش لأي حد.")
    note(pdf, "قول للجنة بصراحة: القواعد تمنع الغش جوه النظام. المحفظة تجريبية ومش متوصلة ببنك. ولو القواعد القديمة لسه منشورة، التطبيق هيرفض الدفع حتى لو الكود سليم.")

    subhead(pdf, "5) ثمانية ملفات تفتحها فوراً")
    table(
        pdf,
        ["لو الدكتور قال افتح كود كذا", "الملف"],
        [
            ["باب التطبيق. شاشة البداية ثم AppRoot.", "MainActivity.kt"],
            ["يوزع الشاشات حسب البوابة: راكب أو سائق أو ممنوع.", "ui/AppRoot.kt"],
            ["حالات Gate والدخول والخروج والبصمة.", "AuthViewModel.kt"],
            ["إنشاء الحساب ووثيقة المستخدم والعربية.", "AuthRepositoryImpl.kt"],
            ["الأجرة 5، والـ 14 مقعد، والرمادي والأحمر والأخضر.", "domain/Models.kt"],
            ["نص الرمز: مواصلة ثم العربية ثم رقم المقعد.", "domain/QrCodec.kt"],
            ["بدء الرحلة والحجز والدفع والنزول. أهم ملف.", "RideRepositoryImpl.kt"],
            ["حارس السيرفر: الأجرة والموافقة والمقعد والدفع.", "firestore.rules"],
        ],
        (128, 62),
    )
    paragraph(pdf, "الكاميرا في ui/passenger/ScanAndPayment.kt. طباعة الرموز في data/SeatQrPdf.kt وشاشة QrBoard داخل DriverScreens.kt. المسارات تحت app/src/main/java/com/mowasalah/app إلا ملف القواعد فهو في جذر المشروع.")

    subhead(pdf, "6) أسئلة متوقعة ورد مختصر")
    bullet(pdf, "ليه Compose مش XML؟ الشاشة دالة Kotlin. الحالة تتغير فيتعيد رسم الجزء ده.")
    bullet(pdf, "ليه MVVM؟ عشان زرار الدفع ميبقاش جواه حساب الأجرة وكتابة Firestore.")
    bullet(pdf, "الرمز بيتولد ويتقرا إزاي؟ ZXing يرسم النص. ML Kit يقرأه. QrCodec يرفض النص الغريب.")
    bullet(pdf, "راكب يحجز كرسيين؟ أيوه. كل كرسي 5 جنيه. نفس الكرسي لا يأخذه اثنان.")
    bullet(pdf, "السائق يغير الأجرة؟ لا. مفيش زرار، وكتابة settings ممنوعة.")
    bullet(pdf, "ليه معاملة؟ عشان مسحين في نفس اللحظة، واحد بس ياخد المقعد.")
    bullet(pdf, "فين الأدمن؟ مفيش شاشة أدمن. الموافقة من كونسول Firebase.")
    bullet(pdf, "الدفع حقيقي؟ لا. المحفظة تجريبية وده قرار متعمد.")
    paragraph(pdf, "بالتوفيق في اللجنة. افتح RideRepositoryImpl لو السؤال عن الرحلة، و firestore.rules لو السؤال عن الأمان، و AuthViewModel لو السؤال عن مين يدخل التطبيق.")
    pdf.output(str(OUT))
    print(OUT)


if __name__ == "__main__":
    build()
