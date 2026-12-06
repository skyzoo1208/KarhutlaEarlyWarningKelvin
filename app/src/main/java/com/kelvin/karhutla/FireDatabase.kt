package com.kelvin.karhutla

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Single-device prototype of the seven ERD entities. No server transmission. */
class FireDatabase(context: Context) : SQLiteOpenHelper(context.applicationContext,"siaga_karhutla_local.db",null,3) {
    companion object {
        fun now():String = SimpleDateFormat("dd MMM yyyy, HH:mm",Locale("id","ID")).format(Date())
        private const val TABLE_USERS = "users"
    }
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("""CREATE TABLE users (id_user INTEGER PRIMARY KEY AUTOINCREMENT,nama TEXT NOT NULL,email TEXT NOT NULL UNIQUE,password_hash TEXT NOT NULL,salt TEXT NOT NULL,no_hp TEXT NOT NULL,role TEXT NOT NULL,created_at TEXT NOT NULL,firebase_uid TEXT UNIQUE)""")
        db.execSQL("""CREATE TABLE reports (id_report INTEGER PRIMARY KEY AUTOINCREMENT,id_user INTEGER NOT NULL,deskripsi TEXT NOT NULL,jenis_kejadian TEXT NOT NULL,latitude REAL NOT NULL,longitude REAL NOT NULL,alamat TEXT NOT NULL,waktu_kejadian TEXT NOT NULL,status TEXT NOT NULL,created_at TEXT NOT NULL,suggested_agency_id INTEGER DEFAULT 0,FOREIGN KEY(id_user) REFERENCES users(id_user))""")
        db.execSQL("""CREATE TABLE report_photos (id_foto INTEGER PRIMARY KEY AUTOINCREMENT,id_report INTEGER NOT NULL,nama_file TEXT NOT NULL,created_at TEXT NOT NULL,FOREIGN KEY(id_report) REFERENCES reports(id_report))""")
        db.execSQL("""CREATE TABLE status_histories (id_history INTEGER PRIMARY KEY AUTOINCREMENT,id_report INTEGER NOT NULL,id_user_pencatat INTEGER NOT NULL,status_sebelumnya TEXT NOT NULL,status_baru TEXT NOT NULL,keterangan TEXT NOT NULL,tanggal_perubahan TEXT NOT NULL,FOREIGN KEY(id_report) REFERENCES reports(id_report),FOREIGN KEY(id_user_pencatat) REFERENCES users(id_user))""")
        db.execSQL("""CREATE TABLE agencies (id_agency INTEGER PRIMARY KEY AUTOINCREMENT,nama_instansi TEXT NOT NULL,alamat TEXT NOT NULL,no_hp TEXT NOT NULL,latitude REAL NOT NULL,longitude REAL NOT NULL,aktif INTEGER NOT NULL DEFAULT 1)""")
        db.execSQL("""CREATE TABLE agency_areas (id_area INTEGER PRIMARY KEY AUTOINCREMENT,id_agency INTEGER NOT NULL,nama_wilayah TEXT NOT NULL,cakupan_wilayah TEXT NOT NULL,south REAL NOT NULL,north REAL NOT NULL,west REAL NOT NULL,east REAL NOT NULL,FOREIGN KEY(id_agency) REFERENCES agencies(id_agency))""")
        db.execSQL("""CREATE TABLE assignments (id_assignment INTEGER PRIMARY KEY AUTOINCREMENT,id_report INTEGER NOT NULL,id_agency INTEGER NOT NULL,id_user_petugas INTEGER NOT NULL,id_user_admin INTEGER NOT NULL,tanggal_penugasan TEXT NOT NULL,catatan TEXT NOT NULL,UNIQUE(id_report,id_agency,id_user_petugas),FOREIGN KEY(id_report) REFERENCES reports(id_report),FOREIGN KEY(id_agency) REFERENCES agencies(id_agency),FOREIGN KEY(id_user_petugas) REFERENCES users(id_user),FOREIGN KEY(id_user_admin) REFERENCES users(id_user))""")
        createDemoUser(db,"Warga Demo","warga@demo.example","Masyarakat","Demo12345")
        createDemoUser(db,"Admin Simulasi","admin@demo.example","Admin","Demo12345")
        createDemoUser(db,"Petugas Simulasi","petugas@demo.example","Petugas","Demo12345")
        addAgencyInternal(db,"Posko Demo Lhokseumawe","Wilayah contoh; bukan kantor resmi",5.185,97.14,5.08,5.29,97.02,97.29)
        addAgencyInternal(db,"Posko Demo Aceh Utara","Wilayah contoh; bukan kantor resmi",5.11,97.01,4.80,5.42,96.78,97.39)
        addAgencyInternal(db,"Posko Demo Aceh Timur","Wilayah contoh; bukan kantor resmi",4.64,97.48,4.37,5.13,97.33,97.94)
    }
    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 3) {
            db.execSQL(
                "ALTER TABLE users ADD COLUMN firebase_uid TEXT"
            )

            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                "idx_users_firebase_uid ON users(firebase_uid)"
            )
        }
    }
    override fun onConfigure(db:SQLiteDatabase) { super.onConfigure(db);db.setForeignKeyConstraintsEnabled(true) }
    private fun passHash(password:String,salt:String):String {
        val spec=PBEKeySpec(password.toCharArray(),salt.toByteArray(Charsets.UTF_8),80000,256)
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.joinToString(""){"%02x".format(it.toInt() and 255)} }
        finally {spec.clearPassword()}
    }
    private fun createDemoUser(db:SQLiteDatabase,name:String,email:String,role:String,password:String) {
        val salt=ByteArray(20).also { SecureRandom().nextBytes(it) }.joinToString(""){"%02x".format(it.toInt() and 255)}
        val values=ContentValues().apply {
            put("nama",name);put("email",email);put("role",role);put("no_hp","");put("salt",salt)
            put("password_hash",passHash(password,salt));put("created_at",now())
        }
        db.insertOrThrow(TABLE_USERS,null,values)
    }
    fun register(name:String,email:String,phone:String,password:String):User? {
        if(name.length<2 || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() || password.length<8) return null
        val salt=ByteArray(20).also {SecureRandom().nextBytes(it)}.joinToString(""){ "%02x".format(it.toInt() and 255) }
        val v=ContentValues().apply {
            put("nama",name.trim());put("email",email.trim().lowercase());put("no_hp",phone.trim());put("role","Masyarakat")
            put("password_hash",passHash(password,salt));put("salt",salt);put("created_at",now())
        }
        return try { val id=writableDatabase.insertOrThrow(TABLE_USERS,null,v);getUser(id) } catch (_:Exception) { null }
    }
    fun login(email:String,password:String):User? {
        readableDatabase.query(TABLE_USERS,null,"email=?",arrayOf(email.trim().lowercase()),null,null,null).use { c ->
            if(!c.moveToFirst()) return null
            val salt=c.str("salt")
            val actual=passHash(password,salt)
            val expected=c.str("password_hash")
            if(!java.security.MessageDigest.isEqual(actual.toByteArray(),expected.toByteArray())) return null
            return c.user()
        }
    }
    fun getUser(id:Long):User? = readableDatabase.query(TABLE_USERS,null,"id_user=?",arrayOf(id.toString()),null,null,null).use {c -> if(c.moveToFirst()) c.user() else null}
    fun officers():List<User> = readableDatabase.query(TABLE_USERS,null,"role=?",arrayOf("Petugas"),null,null,"nama").use{c -> buildList {while(c.moveToNext())add(c.user())}}
    fun updateProfile(user:User,name:String,phone:String):Boolean {
        val v=ContentValues().apply{put("nama",name);put("no_hp",phone)}
        return writableDatabase.update(TABLE_USERS,v,"id_user=?",arrayOf(user.id.toString()))>0
    }
    private fun Cursor.str(key:String)=getString(getColumnIndexOrThrow(key))
    private fun Cursor.num(key:String)=getLong(getColumnIndexOrThrow(key))
    private fun Cursor.dbl(key:String)=getDouble(getColumnIndexOrThrow(key))
    private fun Cursor.user() = User(num("id_user"),str("nama"),str("email"),str("no_hp"),str("role"))
    private fun addAgencyInternal(db:SQLiteDatabase,name:String,address:String,lat:Double,lon:Double,south:Double,north:Double,west:Double,east:Double):Long {
        val v=ContentValues().apply {
            put("nama_instansi",name);put("alamat",address);put("no_hp","");put("latitude",lat);put("longitude",lon);put("aktif",1)
        }
        val id=db.insertOrThrow("agencies",null,v)
        val polygon="[[${south},${west}],[${south},${east}],[${north},${east}],[${north},${west}]]"
        val area=ContentValues().apply {put("id_agency",id);put("nama_wilayah",name);put("cakupan_wilayah",polygon);put("south",south);put("north",north);put("west",west);put("east",east)}
        db.insertOrThrow("agency_areas",null,area)
        return id
    }
    fun agencies():List<Agency> = readableDatabase.rawQuery("""SELECT a.id_agency,a.nama_instansi,a.alamat,a.no_hp,a.latitude,a.longitude,ar.south,ar.north,ar.west,ar.east FROM agencies a JOIN agency_areas ar ON ar.id_agency=a.id_agency WHERE a.aktif=1 ORDER BY a.id_agency""",null).use { c ->
        buildList {while(c.moveToNext()) add(Agency(c.num("id_agency"),c.str("nama_instansi"),c.str("alamat"),c.str("no_hp"),c.dbl("latitude"),c.dbl("longitude"),c.dbl("south"),c.dbl("north"),c.dbl("west"),c.dbl("east")))}
    }
    fun addAgency(admin:User,name:String,lat:Double,lon:Double,span:Double):Long {
        if(admin.role!="Admin" || !FireRules.validCoordinates(lat,lon) || name.isBlank() || span<=0.0) return -1
        return addAgencyInternal(writableDatabase,name,"Area pengujian (bukan resmi)",lat,lon,lat-span,lat+span,lon-span,lon+span)
    }
    fun updateAgency(admin:User,id:Long,name:String,lat:Double,lon:Double,span:Double):Boolean {
        if(admin.role!="Admin" || name.isBlank() || !FireRules.validCoordinates(lat,lon) || span<=0.0 || span>1.0 ||
            !FireRules.validCoordinates(lat-span,lon-span) || !FireRules.validCoordinates(lat+span,lon+span))return false
        val db=writableDatabase
        db.beginTransaction()
        return try {
            val v=ContentValues().apply{put("nama_instansi",name);put("latitude",lat);put("longitude",lon)}
            val n=db.update("agencies",v,"id_agency=?",arrayOf(id.toString()))
            val a=ContentValues().apply{
                put("nama_wilayah",name);put("south",lat-span);put("north",lat+span);put("west",lon-span);put("east",lon+span)
                put("cakupan_wilayah","[[${lat-span},${lon-span}],[${lat-span},${lon+span}],[${lat+span},${lon+span}],[${lat+span},${lon-span}]]")
            }
            db.update("agency_areas",a,"id_agency=?",arrayOf(id.toString()))
            db.setTransactionSuccessful();n>0
        }finally{db.endTransaction()}
    }
    fun deactivateAgency(admin:User,id:Long):Boolean {
        if(admin.role!="Admin")return false
        return writableDatabase.update("agencies",ContentValues().apply{put("aktif",0)},"id_agency=?",arrayOf(id.toString()))>0
    }
    fun createOfficer(admin:User,name:String,email:String,password:String):User? {
        if(admin.role!="Admin" || name.length<2 || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() || password.length<8)return null
        val salt=ByteArray(20).also{SecureRandom().nextBytes(it)}.joinToString(""){"%02x".format(it.toInt() and 255)}
        val v=ContentValues().apply{
            put("nama",name.trim());put("email",email.trim().lowercase());put("no_hp","");put("role","Petugas")
            put("password_hash",passHash(password,salt));put("salt",salt);put("created_at",now())
        }
        return try {val id=writableDatabase.insertOrThrow(TABLE_USERS,null,v);getUser(id)}catch(_:Exception){null}
    }
    fun visibleReports(user:User):List<Incident> {
        val selection=when(user.role) {
            "Admin" -> ""
            "Petugas" -> "WHERE r.id_report IN (SELECT id_report FROM assignments WHERE id_user_petugas=${user.id})"
            else -> "WHERE r.id_user=${user.id}"
        }
        val sql="""SELECT r.*,u.nama AS pelapor FROM reports r JOIN users u ON u.id_user=r.id_user $selection ORDER BY r.id_report DESC"""
        return readableDatabase.rawQuery(sql,null).use{c -> buildList{while(c.moveToNext()) add(c.incident())} }
    }
    private fun Cursor.incident()=Incident(num("id_report"),num("id_user"),str("pelapor"),str("jenis_kejadian"),str("deskripsi"),str("alamat"),str("waktu_kejadian"),dbl("latitude"),dbl("longitude"),str("status"),str("created_at"),num("suggested_agency_id"))
    fun report(id:Long,viewer:User):Incident?=visibleReports(viewer).firstOrNull{it.id==id}
    fun deleteReport(user:User,id:Long):Boolean {
        val r=report(id,user)?:return false
        if(user.role!="Admin" && (user.role!="Masyarakat" || r.reporterId!=user.id)) return false
        val db=writableDatabase
        db.beginTransaction()
        return try {
            db.delete("assignments","id_report=?",arrayOf(id.toString()))
            db.delete("status_histories","id_report=?",arrayOf(id.toString()))
            db.delete("report_photos","id_report=?",arrayOf(id.toString()))
            val n=db.delete("reports","id_report=?",arrayOf(id.toString()))
            if(n>0){db.setTransactionSuccessful();true} else false
        } finally{db.endTransaction()}
    }
    fun updateReportDetails(
        user: User,
        id: Long,
        description: String,
        address: String
    ): Boolean {

        val report = report(id, user) ?: return false

        if (user.role != "Masyarakat") return false
        if (report.reporterId != user.id) return false

        if (report.status != FireRules.PENDING) {
            return false
        }

        if (description.trim().length < 15) {
            return false
        }

        val database = writableDatabase

        val values = ContentValues().apply {
            put("deskripsi", description.trim())
            put("alamat", address.trim())
        }

        database.beginTransaction()

        return try {
            val updated = database.update(
                "reports",
                values,
                "id_report=? AND id_user=? AND status=?",
                arrayOf(
                    id.toString(),
                    user.id.toString(),
                    FireRules.PENDING
                )
            )

            if (updated == 1) {
                appendHistory(
                    database,
                    id,
                    user.id,
                    FireRules.PENDING,
                    FireRules.PENDING,
                    "Pelapor memperbarui deskripsi/lokasi laporan."
                )

                database.setTransactionSuccessful()
            }

            updated == 1

        } finally {
            database.endTransaction()
        }
    }
    fun createReport(user:User,kind:String,description:String,address:String,observedAt:String,lat:Double,lon:Double,photos:List<String>):Long {
        require(user.role=="Masyarakat") { "Hanya pelapor masyarakat dapat membuat laporan." }
        require(kind.isNotBlank() && description.length>=15 && observedAt.isNotBlank() && FireRules.validCoordinates(lat,lon)) {"Laporan tidak valid"}
        val db=writableDatabase
        val candidate=FireRules.agencyCandidate(lat,lon,agencies())
        var id=-1L
        db.beginTransaction()
        try {
            val v=ContentValues().apply {
                put("id_user",user.id);put("jenis_kejadian",kind);put("deskripsi",description);put("alamat",address)
                put("waktu_kejadian",observedAt);put("latitude",lat);put("longitude",lon)
                put("status",FireRules.PENDING);put("created_at",now());put("suggested_agency_id",candidate?.id?:0L)
            }
            id=db.insertOrThrow("reports",null,v)
            for (photo in photos) {
                val row=ContentValues().apply {put("id_report",id);put("nama_file",photo);put("created_at",now())}
                db.insertOrThrow("report_photos",null,row)
            }
            appendHistory(db,id,user.id,"",FireRules.PENDING,"Laporan disimpan di perangkat (simulasi). Belum dikirim ke server atau instansi.")
            db.setTransactionSuccessful()
        } finally {db.endTransaction()}
        return id
    }
    private fun appendHistory(db:SQLiteDatabase,id:Long,actor:Long,old:String,status:String,note:String) {
        val row=ContentValues().apply {put("id_report",id);put("id_user_pencatat",actor);put("status_sebelumnya",old);put("status_baru",status);put("keterangan",note);put("tanggal_perubahan",now())}
        db.insertOrThrow("status_histories",null,row)
    }
    fun history(id:Long,user:User):List<StatusEvent> {
        if(report(id,user)==null)return emptyList()
        return readableDatabase.rawQuery("""SELECT h.*,u.nama as pelapor FROM status_histories h JOIN users u ON u.id_user=h.id_user_pencatat WHERE h.id_report=? ORDER BY h.id_history ASC""",arrayOf(id.toString())).use{c -> buildList {
            while(c.moveToNext())add(StatusEvent(c.num("id_history"),c.num("id_report"),c.str("pelapor"),c.str("status_sebelumnya"),c.str("status_baru"),c.str("keterangan"),c.str("tanggal_perubahan")))
        }}
    }
    fun feed(user:User):List<StatusEvent> = visibleReports(user).flatMap{history(it.id,user)}.sortedByDescending{it.id}
    fun photos(id:Long,user:User):List<String> {
        if(report(id,user)==null)return emptyList()
        return readableDatabase.query("report_photos",arrayOf("nama_file"),"id_report=?",arrayOf(id.toString()),null,null,"id_foto ASC").use{c -> buildList{while(c.moveToNext())add(c.str("nama_file"))}}
    }
    fun assignment(id:Long,user:User):Assignment? {
        if(report(id,user)==null)return null
        return readableDatabase.query("assignments",null,"id_report=?",arrayOf(id.toString()),null,null,"id_assignment DESC","1").use{ c ->
            if(c.moveToFirst())Assignment(c.num("id_report"),c.num("id_agency"),c.num("id_user_petugas"),c.num("id_user_admin"),c.str("tanggal_penugasan"),c.str("catatan")) else null
        }
    }
    fun updateStatus(actor:User,id:Long,next:String,note:String):Boolean {
        val prev=report(id,actor) ?: return false
        if(actor.role=="Masyarakat")return false
        if(actor.role=="Petugas" && next !in listOf(FireRules.IN_PROGRESS,FireRules.DONE,FireRules.INVALID))return false
        if(!FireRules.validStatusUpdate(prev.status,next))return false
        if(next==FireRules.INVALID && note.isBlank())return false
        val db=writableDatabase
        db.beginTransaction()
        return try {
            val updated=db.update("reports",ContentValues().apply{put("status",next)},"id_report=? AND status=?",arrayOf(id.toString(),prev.status))
            if(updated!=1)false else {
                appendHistory(db,id,actor.id,prev.status,next,note.ifBlank{"Status diperbarui oleh ${actor.role} (simulasi)."})
                db.setTransactionSuccessful();true
            }
        } finally{db.endTransaction()}
    }
    fun assign(admin:User,id:Long,agencyId:Long,officer:User,note:String):Boolean {
        if(admin.role!="Admin" || officer.role!="Petugas" || agencies().none{it.id==agencyId})return false
        val r=report(id,admin)?:return false
        if(r.status!=FireRules.VERIFIED)return false
        val db=writableDatabase
        db.beginTransaction()
        return try {
            val v=ContentValues().apply {
                put("id_report",id);put("id_agency",agencyId);put("id_user_petugas",officer.id);put("id_user_admin",admin.id)
                put("tanggal_penugasan",now());put("catatan",note)
            }
            if(db.insertWithOnConflict("assignments",null,v,SQLiteDatabase.CONFLICT_IGNORE)==-1L) false else {
                db.update("reports",ContentValues().apply{put("status",FireRules.ASSIGNED)},"id_report=?",arrayOf(id.toString()))
                appendHistory(db,id,admin.id,FireRules.VERIFIED,FireRules.ASSIGNED,"Penugasan simulasi: ${officer.name}. $note")
                db.setTransactionSuccessful();true
            }
        } finally{db.endTransaction()}
    }
    fun firebaseCitizen(
        uid: String,
        name: String,
        email: String,
        phone: String
    ): User? {
        if (uid.isBlank() || email.isBlank()) return null

        val normalizedEmail = email.trim().lowercase()

        readableDatabase.query(
            "users",
            arrayOf("id_user"),
            "firebase_uid=?",
            arrayOf(uid),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return getUser(cursor.getLong(0))
            }
        }

        // Jangan menghubungkan akun Firebase ke akun demo lokal
        // berdasarkan email saja. Ini mencegah pengambilalihan
        // peran Admin/Petugas lokal.
        val emailExists = readableDatabase.query(
            "users",
            arrayOf("id_user"),
            "email=?",
            arrayOf(normalizedEmail),
            null,
            null,
            null
        ).use { it.moveToFirst() }

        if (emailExists) return null

        val salt = UUID.randomUUID().toString()
        val randomPassword = UUID.randomUUID().toString()

        val values = ContentValues().apply {
            put("firebase_uid", uid)
            put("nama", name.ifBlank {
                normalizedEmail.substringBefore("@")
            })
            put("email", normalizedEmail)
            put("no_hp", phone)
            put("role", "Masyarakat")
            put("salt", salt)
            put("password_hash", passHash(randomPassword, salt))
            put("created_at", now())
        }

        return try {
            val id = writableDatabase.insertOrThrow(
                "users",
                null,
                values
            )
            getUser(id)
        } catch (e: Exception) {
            null
        }
    }
}
