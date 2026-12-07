# The Great One (อยากยิ่งใหญ่) — Forge 1.20.1

## วิธีทำเป็นไฟล์ .jar (ต้องมี JDK 17)

**วิธีที่ง่ายที่สุด (แนะนำ)**
1. ดาวน์โหลด Forge MDK 1.20.1 (47.3.0) จาก https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html (ปุ่ม "Mdk")
2. แตก zip แล้วลบโฟลเดอร์ `src` เดิมของ MDK ทิ้ง
3. คัดลอกโฟลเดอร์ `src` จาก `forge-mod/` ในโปรเจกต์นี้ไปวางแทน
4. แก้ `gradle.properties` ของ MDK: `mod_id=greatone`, `mod_group_id=com.greatone.mod`
5. เปิดเทอร์มินัลในโฟลเดอร์ MDK แล้วรัน

```
./gradlew build        # Windows: gradlew.bat build
```

6. ได้ไฟล์ที่ `build/libs/greatone-1.0.0.jar` → ใส่ในโฟลเดอร์ `mods` ของ Minecraft 1.20.1 + Forge 47.x

**วิธีรันทดสอบในเกมเลย:** `./gradlew runClient`

ถ้าตอนคอมไพล์มี error ชื่อเมธอด/คลาส ส่งข้อความ error มาให้แก้ต่อได้เลย (โค้ดนี้เขียนโดยไม่ได้คอมไพล์จริง)

## คำสั่งทดสอบ (OP)
- `/greatone summon [1|2|3]` เรียกบอสทันที (1 = มีคัตซีนกลายร่างจากแกะ)
- `/greatone kills <0-9>` ตั้งจำนวนครั้งที่ฆ่าแกะ
- `/greatone reset` รีเซ็ตทุกอย่าง (เข้าเกมใหม่เพื่อรับแกะ)

## ปรับค่าความโหด
ไฟล์ `entity/ForgottenGuardianEntity.java` ด้านบนสุด: `PHASE_HP`, `REGEN_PER_SEC`, `ATTACK`, `ULT_AT`

## สร้างเท็กซ์เจอร์ใหม่
`node tools/gen_assets.mjs` (เท็กซ์เจอร์ปัจจุบันเป็นแบบโปรซีเดอรัล ถ้าอยากสวยกว่านี้ให้วาดทับใน Blockbench / Aseprite
ตามเลย์เอาต์ UV ที่ระบุใน `GuardianModel.java`)
