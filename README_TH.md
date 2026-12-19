# ⚔️ Ultimate Cinematic Swords (`cinematicswords`) — Minecraft 1.21.1 Fabric

ม็อดดาบระดับตำนาน 4 เล่มพร้อม **คัทซีนสกิลอลังการ 10–12 วินาทีทุกเล่ม**, เท็กซ์เจอร์พิกเซลอาร์ต **32×32 แบบมีอนิเมชัน 8 เฟรม**, ขอบดำโรงหนัง (Letterbox), FOV ซูม/กระชากความเร็วแสง, กล้องสั่น, แฟลชหน้าจอ, พาร์ติเคิล 3 มิติ และแบนเนอร์ชื่อท่าแบบอนิเมะ!

## 🗡️ ดาบทั้ง 4 เล่มและสกิล (กดคลิกขวาใช้งาน)

1. **Celestial Cleave — ดาบคลื่นสวรรค์ไร้พ่าย** (`cinematicswords:celestial_cleave`)
   - คัทซีน **~10 วินาที**: เวลาหยุดนิ่ง → ชักดาบ + วงแหวนแสงสวรรค์ → พุ่งฟันคลื่นดาบยักษ์ 3 จังหวะติด → ระเบิดคลื่นแสงปิดฉาก
2. **Crimson Eclipse — ดาบอสูรโลหิตจันทรา** (`cinematicswords:crimson_eclipse`)
   - คัทซีน **~11 วินาที**: บรรยากาศมืดแดง + เสียงหัวใจเต้น → วงแหวนจันทราสีเลือดขนาดยักษ์ลอยเหนือหัว → เสาแสงกิโยตินโลหิตถล่มลงมาจากฟ้า → ดูดเลือด (Lifesteal) กลับมาที่ผู้ใช้
3. **Aether Thunderblade — ดาบอัสนีสุริยัน** (`cinematicswords:aether_thunderblade`)
   - คัทซีน **~10 วินาที**: ลอยตัวกลางอากาศ → พายุสายฟ้าหมุนวนเหนือศีรษะ → ทัณฑ์สายฟ้าฟาดล็อกเป้ารัวๆ (Cosmetic Lightning ไม่เผาของ/บ้าน!) → พุ่งลงกระแทกพื้น EMP + บัฟ **Speed IV**
4. **Dimensional Shatterer — ดาบผ่ามิติแสงฉีกขอบฟ้า** (`cinematicswords:dimensional_shatterer`)
   - คัทซีน **~12 วินาที**: FOV ซูมเข้าแล้วกระชากออกสู่ความเร็วแสง → ฟันฉีกมิติกว่า **40+ เส้น** ทั้งในโลก 3D และพาดผ่านหน้าจอพร้อมเศษคริสตัลกระจาย → หยุดนิ่งค้างกลางอากาศ + เสียงเก็บดาบ *กริ๊ก!* → **รอยแยกทั้งหมดระเบิดพร้อมกันเป็นคลื่นกาแล็กซี (95 ดาเมจเวทวงกว้าง)!**

*(หมายเหตุ: สกิลไม่ทำร้ายผู้เล่นอื่น, สัตว์เลี้ยงที่เชื่องแล้ว, ชาวบ้าน และ Armor Stand)*

## ⚡ คำสั่งเสกทดสอบในเกม (Creative / เปิด Cheats)
```
/give @s cinematicswords:celestial_cleave
/give @s cinematicswords:crimson_eclipse
/give @s cinematicswords:aether_thunderblade
/give @s cinematicswords:dimensional_shatterer
```
หรือหยิบจากแท็บ Creative ชื่อ **Ultimate Cinematic Swords**

## ☁️ วิธีแปลงเป็น `.jar` ฟรีบนเว็บด้วย GitHub Actions (ไม่ต้องลง Gradle ในคอม!)
ในไฟล์ `.zip` นี้แนบไฟล์ `.github/workflows/build.yml` มาให้ครบแล้วค่ะ:
1. สมัคร/เข้าเว็บ **GitHub.com** แล้วกด **New repository** (ตั้งชื่ออะไรก็ได้ เช่น `cinematicswords`)
2. แตกไฟล์ `cinematicswords-fabric-1.21.1.zip` แล้วอัปโหลดไฟล์และโฟลเดอร์**ทั้งหมด**ขึ้น Repository นั้น *(อย่าลืมให้มีโฟลเดอร์ `.github/workflows/build.yml` ติดไปด้วยนะคะ)*
3. ไปที่แท็บ **Actions** → กดรันเวิร์กโฟลว์ **Build Cinematic Swords JAR** (หรือรอมันรันอัตโนมัติหลังอัปโหลด)
4. พอขึ้นติ๊กถูกสีเขียว กดเข้าไปด้านในแล้วดาวน์โหลด Artifact ชื่อ **`cinematicswords-1.21.1-jar`**
5. แตกไฟล์แล้วนำ **`cinematicswords-1.0.0.jar`** ไปวางใน `.minecraft/mods/` คู่กับ **Fabric Loader 1.21.1** และ **Fabric API** แล้วเข้าเกมได้เลย!

## 💻 วิธีบิลด์ในคอมเอง (ถ้ามี JDK 21)
1. วางไฟล์ในโฟลเดอร์เทมเพลตจาก `fabricmc.net/use/template/` (MC `1.21.1`, Yarn) แล้ววางโฟลเดอร์ `src/` ทับลงไป
2. รัน `.\gradlew.bat build` (PowerShell) หรือ `gradle build` (ถ้าติดตั้ง Gradle ไว้แล้ว)
3. หยิบไฟล์ **`build/libs/cinematicswords-1.0.0.jar`** *(ตัวที่ไม่มี `-sources`)* ไปใส่ `.minecraft/mods/`
