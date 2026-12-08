package backend;

import backend.auth.*;
import backend.models.*;
import backend.storage.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
 
/** Backend tests for ICTD IMS. Run from an empty folder. Prints PASS/FAIL per test. */
public class BackendTests {
    static int pass = 0, fail = 0;
 
    // Print one result line
    static void check(String id, String name, boolean ok, String note) {
        System.out.println((ok ? "PASS " : "FAIL ") + id + "  " + name + (note.isEmpty() ? "" : "  [" + note + "]"));
        if (ok) pass++; else fail++;
    }
    static void check(String id, String name, boolean ok) { check(id, name, ok, ""); }
    static void info(String id, String text) { System.out.println("INFO " + id + "  " + text); }
 
    static Path tmp(String name) throws IOException {
        Path p = Paths.get("ictd_test_work", name);
        if (Files.exists(p)) deleteAll(p);
        Files.createDirectories(p);
        return p;
    }
    static void deleteAll(Path p) throws IOException {
        if (Files.isDirectory(p)) try (var s = Files.list(p)) { for (Path c : (Iterable<Path>) s::iterator) deleteAll(c); }
        Files.deleteIfExists(p);
    }
    // Make saving fail: replace the data file with a folder of the same name
    static void breakFile(Path file) throws IOException {
        Files.deleteIfExists(file);
        Files.createDirectory(file);
    }
    static String[] equip(String name) {
        return new String[]{"2026-10-13", "Registrar", "Ana", name, "", "", "", "Ben"};
    }

    interface Section { void run() throws Exception; }
    static void section(String name, Section s) {
        try { s.run(); }
        catch (Throwable e) { check("ERR", name + " stopped by " + e, false); }
    }

    public static void main(String[] a) throws Exception {
        if (Files.exists(Paths.get("ictd_test_work"))) deleteAll(Paths.get("ictd_test_work"));
        section("hashTable", BackendTests::hashTable);
        section("accounts", BackendTests::accounts);
        section("logs", BackendTests::logs);
        section("attendance", BackendTests::attendance);
        section("persistence", BackendTests::persistence);
        section("rollback", BackendTests::rollback);
        System.out.println("\nTOTAL: " + pass + " passed, " + fail + " failed");
    }

    // ---------- HashTable: T-16, T-24, T-25 ----------
    static void hashTable() {
        HashTable<String> t = new HashTable<>();
        for (int i = 1; i <= 13; i++) t.put("k" + i, "v" + i);
        boolean all = t.size() == 13;
        for (int i = 1; i <= 13; i++) all &= ("v" + i).equals(t.get("k" + i));
        check("T-16", "13 entries (resize) all retrievable", all);
        HashTable<String> big = new HashTable<>();
        for (int i = 0; i < 5000; i++) big.put("key" + i, "v" + i);
        boolean ok = big.size() == 5000 && big.values().size() == 5000;
        for (int i = 0; i < 5000; i += 7) ok &= ("v" + i).equals(big.get("key" + i));
        check("T-16", "5,000 entries after many resizes", ok);

        HashTable<String> c = new HashTable<>();
        String[] keys = {"AaAa", "AaBB", "BBAa", "BBBB"};   // same hash code
        boolean same = keys[0].hashCode() == keys[3].hashCode();
        for (String k : keys) c.put(k, "val-" + k);
        for (String k : keys) same &= ("val-" + k).equals(c.get(k));
        check("T-24", "colliding keys retrieved independently", same);

        // chain order: front insertion, so BBBB is head and AaAa is tail
        check("T-25", "remove head of chain", "val-BBBB".equals(c.remove("BBBB")) && c.get("AaAa") != null && c.size() == 3);
        check("T-25", "remove middle of chain", "val-AaBB".equals(c.remove("AaBB")) && c.get("BBAa") != null && c.size() == 2);
        check("T-25", "remove tail of chain", "val-AaAa".equals(c.remove("AaAa")) && c.get("BBAa") != null && c.size() == 1);
        check("T-25", "remove only node", "val-BBAa".equals(c.remove("BBAa")) && c.size() == 0);
        check("T-25", "missing key: get/remove return null", c.get("none") == null && c.remove("none") == null && !c.containsKey("none"));

        HashTable<String> u = new HashTable<>();
        u.put("x", "1"); u.put("x", "2");
        check("T-16", "update existing key keeps size 1", u.size() == 1 && "2".equals(u.get("x")));
    }

    // ---------- Accounts: T-02, T-03, T-08, T-10, T-11, T-27 ----------
    static void accounts() throws Exception {
        Path d = tmp("acc");
        String f = d.resolve("accounts.txt").toString();
        AccountStorage s = new AccountStorage(f);
        s.addAccount("Ana Cruz", "ana", "secret1".toCharArray(), AccountStorage.ROLE_SECRETARY);
        s.addAccount("Ben Lim", "ben", "secret1".toCharArray(), AccountStorage.ROLE_TECHNICIAN);
        check("T-01", "valid login returns the account", s.verifyLogin("ana", "secret1".toCharArray()) != null);
        check("T-02", "wrong password rejected", s.verifyLogin("ana", "wrong99".toCharArray()) == null);
        check("T-03", "unknown username rejected", s.verifyLogin("zzz", "secret1".toCharArray()) == null);
        check("T-08", "SHA-256 works in this JDK (account saved)", Files.readAllLines(Paths.get(f)).size() >= 4);
        List<String> lines = new ArrayList<>();
        for (String l : Files.readAllLines(Paths.get(f))) if (!l.startsWith("#") && !l.isBlank()) lines.add(l);
        String[] p1 = lines.get(0).split("\\|"), p2 = lines.get(1).split("\\|");
        check("T-08", "same password -> different salt and hash",!p1[3].equals(p2[3]) && !p1[4].equals(p2[4]), "stored hash is not the plain password: " + !lines.get(0).contains("secret1"));
        boolean dup = false;
        try { s.addAccount("Other", "ANA", "secret1".toCharArray(), AccountStorage.ROLE_SECRETARY); } catch (IllegalArgumentException e) { dup = true; }
        check("T-11", "duplicate username in other letter case rejected", dup);
        boolean res = false;
        try { s.addAccount("X", "Admin", "secret1".toCharArray(), AccountStorage.ROLE_SECRETARY); } catch (IllegalArgumentException e) { res = true; }
        check("T-11", "reserved username admin rejected", res);
        boolean sp = false, shortPw = false, bar = false, badRole = false;
        try { s.addAccount("X", "a b", "secret1".toCharArray(), AccountStorage.ROLE_SECRETARY); } catch (IllegalArgumentException e) { sp = true; }
        try { s.addAccount("X", "cy", "abc".toCharArray(), AccountStorage.ROLE_SECRETARY); } catch (IllegalArgumentException e) { shortPw = true; }
        try { s.addAccount("X|Y", "dee", "secret1".toCharArray(), AccountStorage.ROLE_SECRETARY); } catch (IllegalArgumentException e) { bar = true; }
        try { s.addAccount("X", "eve", "secret1".toCharArray(), "Boss"); } catch (IllegalArgumentException e) { badRole = true; }
        check("T-12", "space in username, short password, pipe in name, bad role all rejected", sp && shortPw && bar && badRole);
        check("T-11", "username with spaces around is trimmed to the same key", s.findAccount("  Ana ") != null);
        for (int i = 0; i < 300; i++) s.addAccount("User" + i, "user" + i, "secret1".toCharArray(), AccountStorage.ROLE_READS_SCHOLAR);
        check("T-10", "login lookup with 300 accounts", s.verifyLogin("user250", "secret1".toCharArray()) != null && s.verifyLogin("user250", "x".toCharArray()) == null);
        String oldSalt = p1[3], oldHash = p1[4];
        s.resetPassword("ana", "newpass1".toCharArray());
        check("T-27", "reset: old password rejected, new accepted",
              s.verifyLogin("ana", "secret1".toCharArray()) == null && s.verifyLogin("ana", "newpass1".toCharArray()) != null);
        String[] p3 = null;
        for (String l : Files.readAllLines(Paths.get(f))) if (l.contains("|ana|")) p3 = l.split("\\|");
        check("T-27", "reset creates a new salt and a new hash", p3 != null && !p3[3].equals(oldSalt) && !p3[4].equals(oldHash));
        check("T-27", "reset on missing account returns false", !s.resetPassword("nobody", "newpass1".toCharArray()));
        boolean del = s.deleteAccount("ben");
        AccountStorage re = new AccountStorage(f);
        check("T-06", "deleted account stays deleted after restart", del && re.findAccount("ben") == null && re.findAccount("ana") != null);
        check("T-06", "delete missing account returns false", !s.deleteAccount("nobody"));
        List<AccountStorage.Account> list = s.getAllAccounts();
        boolean sorted = true;
        for (int i = 1; i < list.size(); i++) sorted &= list.get(i - 1).getUsername().compareToIgnoreCase(list.get(i).getUsername()) <= 0;
        check("T-09", "account list sorted by username (ignoring case)", sorted);
 
        // Login logic uses data/accounts.txt in the current folder; skip if real data is there
        Path dataFile = Paths.get("data", "accounts.txt");
        if (Files.exists(dataFile)) {
            info("T-01", "LoginLogic checks skipped: data/accounts.txt already exists here (run from an empty folder)");
        } else {
            AccountStorage def = new AccountStorage();
            def.addAccount("Cy Tan", "cyt", "secret1".toCharArray(), AccountStorage.ROLE_OFFICE_HEAD);
            LoginLogic ll = new LoginLogic();
            check("T-01", "LoginLogic: valid account -> ACCOUNT", ll.login("cyt", "secret1".toCharArray()).getStatus() == LoginLogic.Status.ACCOUNT);
            check("T-02", "LoginLogic: wrong password -> INVALID", ll.login("cyt", "bad".toCharArray()).getStatus() == LoginLogic.Status.INVALID);
            check("T-03", "LoginLogic: unknown user -> INVALID", ll.login("nope", "secret1".toCharArray()).getStatus() == LoginLogic.Status.INVALID);
            check("T-12", "LoginLogic: empty fields -> EMPTY_FIELDS", ll.login("", "".toCharArray()).getStatus() == LoginLogic.Status.EMPTY_FIELDS);
            check("T-01", "LoginLogic: default administrator -> ADMIN", ll.login("admin", "#ictdunoradmin2026".toCharArray()).getStatus() == LoginLogic.Status.ADMIN);
            deleteAll(Paths.get("data"));   // remove the files this test created
        }
        info("T-04", "FINDING: AccountStorage has no role check; the role is enforced only by which dashboard opens");
    }
 
    // ---------- Logs: T-06, T-09, T-12, T-13, T-17, T-18, T-19 ----------
    static void logs() throws Exception {
        Path d = tmp("logs");
        for (LogType type : LogType.values()) {
            LogStorage s = new LogStorage(type, d.toString());
            String[] v = new String[type.getFieldCount()];
            String[] fields = type.getFields();
            for (int i = 0; i < v.length; i++) v[i] = type.isDateField(fields[i]) ? "2026-10-13" : "x" + i;
            LogRecord r = s.add(v);
            check("T-09", "add entry in " + type.getTitle(), r != null && s.find(r.getId()) != null && r.getStatus().equals(type.getStartStatus()));
        }
        LogStorage s = new LogStorage(LogType.INCOMING_EQUIPMENT, d.toString());
        boolean req = false;
        String[] bad = equip("Laptop"); bad[2] = "";
        try { s.add(bad); } catch (IllegalArgumentException e) { req = e.getMessage().contains("End-user"); }
        check("T-12", "required field empty rejected with the field name", req);
        boolean dt = false;
        String[] bd = equip("Laptop"); bd[0] = "2026-13-45";
        try { s.add(bd); } catch (IllegalArgumentException e) { dt = true; }
        check("T-13", "impossible date rejected", dt);
        boolean fmt = false;
        String[] bf = equip("Laptop"); bf[0] = "13/10/2026";
        try { s.add(bf); } catch (IllegalArgumentException e) { fmt = true; }
        check("T-13", "wrong date format rejected", fmt);
        LogRecord opt = s.add(equip("Printer"));
        check("T-17", "optional fields left empty accepted", opt != null);
        boolean wrongCount = false;
        try { s.add(new String[]{"a"}); } catch (IllegalArgumentException e) { wrongCount = true; }
        check("T-12", "wrong number of fields rejected", wrongCount);
        // special characters
        String[] sp = equip("Desk|top \\ A\nB");
        LogRecord rs = s.add(sp);
        LogStorage re = new LogStorage(LogType.INCOMING_EQUIPMENT, d.toString());
        LogRecord back = re.find(rs.getId());
        check("T-18", "pipe, backslash and newline survive save and reload", back != null && back.getValue(3).equals("Desk|top \\ A\nB"),
              back == null ? "record missing" : "got: " + back.getValue(3).replace("\n", "\\n"));
        check("T-18", "FileText round trip", Arrays.equals(FileText.split(FileText.join("a|b", "c\\d", "e\nf", "")), new String[]{"a|b", "c\\d", "e\nf", ""}));
        // update, status, delete
        boolean up = s.update(rs.getId(), equip("Monitor")) && s.find(rs.getId()).getValue(3).equals("Monitor") && s.find(rs.getId()).getId() == rs.getId();
        check("T-09", "update keeps the id and changes the values", up);
        boolean st = s.setStatus(rs.getId(), "Done") && s.find(rs.getId()).getStatus().equals("Done");
        check("T-09", "status change (Pending -> Done)", st);
        check("T-09", "update/delete of a missing id return false", !s.update(9999, equip("X")) && !s.delete(9999) && !s.setStatus(9999, "Done"));
        int before = s.getAll().size();
        boolean dl = s.delete(rs.getId());
        LogStorage re2 = new LogStorage(LogType.INCOMING_EQUIPMENT, d.toString());
        check("T-06", "deleted entry stays deleted after restart", dl && re2.find(rs.getId()) == null && re2.getAll().size() == before - 1);
        List<LogRecord> all = s.getAll();
        boolean desc = true;
        for (int i = 1; i < all.size(); i++) desc &= all.get(i - 1).getId() > all.get(i).getId();
        check("T-09", "log list newest (highest id) first", desc);
        // missing folder
        Path nd = Paths.get("ictd_test_work", "newfolder", "deeper");
        if (Files.exists(nd)) deleteAll(Paths.get("ictd_test_work", "newfolder"));
        new LogStorage(LogType.EQUIPMENT_REQUEST, nd.toString());
        check("T-19", "missing data folder and file created automatically", Files.exists(nd.resolve("logs_equipment_request.txt")));
        // damaged lines
        Path file = d.resolve("logs_incoming_equipment.txt");
        int good = new LogStorage(LogType.INCOMING_EQUIPMENT, d.toString()).getAll().size();
        Files.write(file, List.of("garbage line", "x|y", "abc|Pending|1|2|3|4|5|6|7|8"), StandardOpenOption.APPEND);
        int after = new LogStorage(LogType.INCOMING_EQUIPMENT, d.toString()).getAll().size();
        check("T-20", "damaged lines are skipped, good records still load", after == good, "loaded " + after + " of " + good + "; no warning is given to the user");
    }
 
    // ---------- Attendance: T-07, T-14, T-15 ----------
    static void attendance() throws Exception {
        Path d = tmp("att");
        AttendanceStorage s = new AttendanceStorage(d.resolve("attendance.txt").toString());
        boolean noSpn = false;
        try { s.timeIn("ana", "", "Ana", "Cruz"); } catch (IllegalArgumentException e) { noSpn = true; }
        check("T-12", "time-in without SPN rejected", noSpn);
        boolean noOut = false;
        try { s.timeOut("ana"); } catch (IllegalStateException e) { noOut = true; }
        check("T-15", "time-out without time-in rejected", noOut);
        AttendanceStorage.Record r = s.timeIn("ana", "SPN-1", "Ana", "Cruz");
        check("T-14", "time-in recorded with a time from the clock", r.getMorningIn().matches("\\d\\d:\\d\\d (AM|PM)") && r.getMorningOut().isEmpty(), r.getMorningIn());
        boolean dup = false;
        try { s.timeIn("ana", "SPN-1", "Ana", "Cruz"); } catch (IllegalStateException e) { dup = true; }
        check("T-14", "second time-in on the same day rejected", dup);
        AttendanceStorage.Record o = s.timeOut("ana");
        check("T-15", "time-out recorded after time-in", !o.getMorningOut().isEmpty());
        boolean dup2 = false;
        try { s.timeOut("ana"); } catch (IllegalStateException e) { dup2 = true; }
        check("T-15", "second time-out rejected", dup2);
        s.timeIn("ben", "SPN-2", "Ben", "Lim");
        check("T-07", "history contains only the scholar's own records",
              s.getRecordsFor("ana").size() == 1 && s.getRecordsFor("ben").size() == 1 && s.getRecordsFor("ANA").size() == 1);
        check("T-07", "latest record and today's record found", s.getLatestRecord("ana") != null && s.getToday("ana") != null && s.getToday("zed") == null);
    }
 
    // ---------- Persistence: T-21, T-22 ----------
    static void persistence() throws Exception {
        Path d = tmp("persist");
        LogStorage s = new LogStorage(LogType.OUTGOING_EQUIPMENT, d.toString());
        int id1 = s.add(equip("A")).getId(), id2 = s.add(equip("B")).getId(), id3 = s.add(equip("C")).getId();
        LogStorage re = new LogStorage(LogType.OUTGOING_EQUIPMENT, d.toString());
        check("T-21", "3 entries remain after restart", re.getAll().size() == 3 && re.find(id2) != null);
        int id4 = re.add(equip("D")).getId();
        check("T-21", "new id after restart does not collide with an existing id", id4 != id1 && id4 != id2 && id4 != id3, "new id " + id4);
        re.delete(id4);
        LogStorage re2 = new LogStorage(LogType.OUTGOING_EQUIPMENT, d.toString());
        int id5 = re2.add(equip("E")).getId();
        info("T-21", "FINDING: after deleting the newest entry (id " + id4 + ") and restarting, the next id is " + id5 + (id5 == id4 ? " -> the deleted id is reused" : " -> not reused"));
        AttendanceStorage a = new AttendanceStorage(d.resolve("att.txt").toString());
        a.timeIn("ana", "SPN-1", "Ana", "Cruz"); a.timeOut("ana");
        AttendanceStorage a2 = new AttendanceStorage(d.resolve("att.txt").toString());
        AttendanceStorage.Record r = a2.getToday("ana");
        check("T-22", "attendance (time-in and time-out) remains after restart", r != null && !r.getMorningIn().isEmpty() && !r.getMorningOut().isEmpty());
    }
 
    // ---------- Rollback after a failed save: T-23 ----------
    static void rollback() throws Exception {
        Path d = tmp("rb");
        // logs
        LogStorage s = new LogStorage(LogType.INCOMING_EQUIPMENT, d.toString());
        LogRecord keep = s.add(equip("Keep"));
        LogRecord toDelete = s.add(equip("Delete me"));
        breakFile(d.resolve("logs_incoming_equipment.txt"));
        int n = s.getAll().size();
        boolean addFail = false;
        try { s.add(equip("New")); } catch (IOException e) { addFail = true; }
        check("T-23", "failed save on add: error raised, entry not kept", addFail && s.getAll().size() == n);
        boolean upFail = false;
        try { s.update(keep.getId(), equip("Changed")); } catch (IOException e) { upFail = true; }
        check("T-23", "failed save on update: old values restored", upFail && s.find(keep.getId()).getValue(3).equals("Keep"));
        boolean stFail = false;
        try { s.setStatus(keep.getId(), "Done"); } catch (IOException e) { stFail = true; }
        check("T-23", "failed save on status change: old status restored", stFail && s.find(keep.getId()).getStatus().equals("Pending"));
        boolean delFail = false;
        try { s.delete(toDelete.getId()); } catch (IOException e) { delFail = true; }
        check("T-23", "failed save on delete: record restored", delFail && s.find(toDelete.getId()) != null);
        // accounts
        String af = d.resolve("accounts.txt").toString();
        AccountStorage as = new AccountStorage(af);
        as.addAccount("Ana", "ana", "secret1".toCharArray(), AccountStorage.ROLE_SECRETARY);
        breakFile(d.resolve("accounts.txt"));
        boolean aF = false, rF = false, dF = false;
        try { as.addAccount("Ben", "ben", "secret1".toCharArray(), AccountStorage.ROLE_SECRETARY); } catch (IOException e) { aF = true; }
        try { as.resetPassword("ana", "newpass1".toCharArray()); } catch (IOException e) { rF = true; }
        try { as.deleteAccount("ana"); } catch (IOException e) { dF = true; }
        check("T-23", "failed save on account add: account not kept", aF && as.findAccount("ben") == null);
        check("T-23", "failed save on password reset: old password still works", rF && as.verifyLogin("ana", "secret1".toCharArray()) != null);
        check("T-23", "failed save on account delete: account restored", dF && as.findAccount("ana") != null);
        // attendance
        Path ad = tmp("rb2");
        AttendanceStorage at = new AttendanceStorage(ad.resolve("attendance.txt").toString());
        breakFile(ad.resolve("attendance.txt"));
        boolean tiF = false;
        try { at.timeIn("ana", "SPN-1", "Ana", "Cruz"); } catch (IOException e) { tiF = true; }
        check("T-23", "failed save on time-in: no record kept", tiF && at.getToday("ana") == null);
        Path ad2 = tmp("rb3");
        AttendanceStorage at2 = new AttendanceStorage(ad2.resolve("attendance.txt").toString());
        at2.timeIn("ana", "SPN-1", "Ana", "Cruz");
        breakFile(ad2.resolve("attendance.txt"));
        boolean toF = false;
        try { at2.timeOut("ana"); } catch (IOException e) { toF = true; }
        check("T-23", "failed save on time-out: time-out not kept", toF && at2.getToday("ana").getMorningOut().isEmpty());
    }
}
