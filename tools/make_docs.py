"""Tạo lại hai tài liệu hư cấu: python tools/make_docs.py (cần reportlab và font DejaVu)."""
import base64
from reportlab.lib.pagesizes import A4
from reportlab.lib.pdfencrypt import StandardEncryption
from reportlab.lib.styles import ParagraphStyle
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer

F = "/usr/share/fonts/truetype/dejavu/"
pdfmetrics.registerFont(TTFont("V", F + "DejaVuSans.ttf"))
pdfmetrics.registerFont(TTFont("VB", F + "DejaVuSans-Bold.ttf"))
H = ParagraphStyle("h", fontName="VB", fontSize=15, leading=20, spaceAfter=14)
T = ParagraphStyle("t", fontName="V", fontSize=11, leading=18, spaceAfter=6)
BAR = '<font backColor="black" color="black">XXXXXXXXXX</font>'
NOTE = "Tài liệu hư cấu trong trò chơi. Không liên quan đến người, tổ chức hay công nghệ có thật."

def make(name, password, title, lines):
    doc = SimpleDocTemplate("kho_luu_tru/" + name, pagesize=A4, title=name,
                            encrypt=StandardEncryption(password, canModify=0))
    story = [Paragraph(title, H)] + [Paragraph(x, T) for x in lines]
    doc.build(story + [Spacer(1, 30), Paragraph(NOTE, T)])

code = base64.b64encode(b"CANPHONGTRANG").decode()
make("MN-016.pdf", "HOATULIP016", "DỰ ÁN MỘ NA · HỒ SƠ ĐỐI TƯỢNG MN-016", [
    "Họ tên: " + BAR,
    "Tuổi (mã hex): 31 36",
    "Gia đình: cha mẹ đã mất. Người giám hộ: " + BAR,
    "Sức khỏe: bệnh giai đoạn cuối, không còn khả năng điều trị khỏi. Chẩn đoán: " + BAR,
    "Tham gia: thử nghiệm thu tín hiệu thần kinh và dữ liệu ký ức để dựng môi trường tương tác số.",
    "Tên đối tượng tự chọn trong môi trường (Base64): Qg==",
    "Ghi chú: đối tượng thường hỏi có được trồng hoa ở đó không.",
    "Phụ lục kỹ thuật PL-02 được giữ riêng. Mật khẩu để ở phòng mô phỏng.",
    "Mã xác nhận đã đọc (Base64): " + code,
])
make("PL-02.pdf", "TINHIEU", "PHỤ LỤC PL-02 · CÁCH MÔI TRƯỜNG MÔ PHỎNG HOẠT ĐỘNG", [
    "Cơ thể đối tượng vẫn ở cơ sở nghiên cứu. Môi trường số chỉ nhận và phản hồi tín hiệu.",
    "Đối tượng không được sao chép hay chuyển đi nơi khác. Kết nối cần cơ thể còn hoạt động.",
    "Khi thể trạng yếu đi: phản hồi chậm, khó truy xuất ký ức gần, mất kết nối.",
    "Cái chết trong môi trường mô phỏng không gây hại cho cơ thể; phiên được khởi tạo lại.",
    "Thời gian còn lại: không thể dự đoán.",
])
print(code)
