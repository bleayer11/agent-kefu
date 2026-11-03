package com.example.agentcs.util;

import com.alibaba.druid.pool.DruidDataSource;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 数据源 + 初始化。
 * <p>
 * JavaEE 原生项目里没有 Spring 的自动装配，所以连接池、建表、种子数据
 * 都放在这里由 AppInitListener 在应用启动时手工执行一次。
 * 这一步也正好是答辩时可以讲的"生命周期"知识点。
 */
public final class Db {

    private static DruidDataSource dataSource;
    private static final Properties PROPS = new Properties();

    private Db() {
    }

    public static synchronized void init() {
        if (dataSource != null) {
            return;
        }
        try {
            loadProperties();
            String url = PROPS.getProperty("db.url");
            String username = PROPS.getProperty("db.username");
            String password = PROPS.getProperty("db.password");
            boolean autoInit = Boolean.parseBoolean(PROPS.getProperty("db.autoInit", "true"));

            Class.forName("com.mysql.cj.jdbc.Driver");
            if (autoInit) {
                createDatabaseIfAbsent(url, username, password);
            }

            DruidDataSource ds = new DruidDataSource();
            ds.setUrl(url);
            ds.setUsername(username);
            ds.setPassword(password);
            ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
            ds.setInitialSize(2);
            ds.setMinIdle(2);
            ds.setMaxActive(Integer.parseInt(PROPS.getProperty("db.poolSize", "10")));
            ds.setMaxWait(5000);
            // 借出连接前先探活，避免拿到被 MySQL 因为 wait_timeout 掐断的死连接
            ds.setValidationQuery("select 1");
            ds.setTestWhileIdle(true);
            ds.setTestOnBorrow(false);
            ds.init();
            dataSource = ds;

            if (autoInit) {
                runSqlScript("db/schema.sql");
                seedUsers();
                seedKnowledge();
            }
            System.out.println("[Db] 数据源初始化完成");
        } catch (Exception e) {
            throw new IllegalStateException(
                    "请检查 db.properties 里的 url/username/password，以及 MySQL 是否已启动", e);
        }
    }

    public static Connection getConnection() throws java.sql.SQLException {
        if (dataSource == null) {
            init();
        }
        return dataSource.getConnection();
    }

    public static synchronized void close() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    public static String prop(String key, String defaultValue) {
        if (PROPS.isEmpty()) {
            loadProperties();
        }
        return PROPS.getProperty(key, defaultValue);
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private static void loadProperties() {
        try (InputStream in = Db.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new IllegalStateException("classpath 下找不到 db.properties");
            }
            PROPS.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("读取 db.properties 失败", e);
        }
    }

    /** 连到 server 级别，建库（库不存在时自动创建，省掉手工导入的步骤）。 */
    private static void createDatabaseIfAbsent(String url, String username, String password) throws Exception {
        int q = url.indexOf('?');
        String noQuery = q >= 0 ? url.substring(0, q) : url;
        String query = q >= 0 ? url.substring(q) : "?useSSL=false&serverTimezone=Asia/Shanghai";
        int slash = noQuery.lastIndexOf('/');
        if (slash < 0) {
            return;
        }
        String dbName = noQuery.substring(slash + 1);
        if (dbName.isEmpty()) {
            return;
        }
        String serverUrl = noQuery.substring(0, slash + 1) + query;
        try (Connection c = DriverManager.getConnection(serverUrl, username, password);
             Statement st = c.createStatement()) {
            st.execute("CREATE DATABASE IF NOT EXISTS `" + dbName
                    + "` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
    }

    /** 按分号切分并逐条执行脚本。作业用的 DDL 里没有存储过程，简单切分即可。 */
    private static void runSqlScript(String resource) throws Exception {
        String sql;
        try (InputStream in = Db.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                return;
            }
            sql = readAll(in);
        }
        /*
         * 坑：不能直接 sql.split(";") 然后"跳过以 -- 开头的片段"。
         * 因为脚本里每条语句前面都有注释行，切分后注释会和后面的 CREATE TABLE
         * 粘成一段，一旦 skip 就把建表语句一起丢掉了（表现为表不存在）。
         * 正确做法是先把注释整行剥掉，得到纯净 SQL，再按分号切。
         */
        StringBuilder clean = new StringBuilder(sql.length());
        for (String line : sql.split("\\r?\\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("--")) {
                continue;
            }
            int commentAt = t.indexOf("--");
            if (commentAt > 0) {
                t = t.substring(0, commentAt).trim();
            }
            if (!t.isEmpty()) {
                clean.append(t).append('\n');
            }
        }
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            for (String stmt : clean.toString().split(";")) {
                String s = stmt.trim();
                if (s.isEmpty()) {
                    continue;
                }
                st.execute(s);
            }
        }
    }

    private static void seedUsers() throws Exception {
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement("select count(*) from sys_user");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        String[][] users = {
                {"admin", "123456", "系统管理员", "ADMIN"},
                {"kefu", "123456", "客服小李", "AGENT"},
                {"user", "123456", "张三", "USER"}
        };
        String sql = "insert into sys_user(username, password, real_name, role) values(?,?,?,?)";
        try (Connection c = getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] u : users) {
                ps.setString(1, u[0]);
                ps.setString(2, PasswordUtil.hash(u[1]));
                ps.setString(3, u[2]);
                ps.setString(4, u[3]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** 写入演示知识库，保证第一次启动就能演示检索效果。 */
    private static void seedKnowledge() throws Exception {
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement("select count(*) from kb_document");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        String[][] docs = {
                {"退换货政策", "售后",
                        "本店支持7天无理由退换货，商品需保持完好、吊牌未剪、不影响二次销售。"
                        + "生鲜类、定制类商品不支持7天无理由退货。"
                        + "退货流程：在订单详情页点击申请退货，填写退货原因并上传商品照片，"
                        + "客服审核通过后会生成退货地址，请使用快递寄回并在订单里填写寄回单号。"
                        + "仓库签收后3个工作日内完成退款，退款原路返回，银行卡到账一般需要1到5个工作日。"},
                {"物流时效说明", "物流",
                        "现货商品在付款后24小时内发出，预售商品按商品页标注的发货时间发出。"
                        + "江浙沪皖地区一般次日达，其他地区2到4天，新疆西藏等偏远地区需要5到8天。"
                        + "节假日和大型促销期间物流会有所延迟，请以物流详情页为准。"
                        + "如果物流信息超过48小时没有更新，可以联系客服帮你催促快递公司。"},
                {"会员积分规则", "会员",
                        "会员每消费1元累积1积分，积分在订单确认收货后到账。"
                        + "积分可以在下单时抵扣，100积分抵1元，单笔订单最多抵扣订单金额的20%。"
                        + "积分有效期为获取之日起12个月，过期自动清零，请及时使用。"
                        + "会员等级分为普通会员、银卡、金卡、钻石四个等级，"
                        + "累计消费满1000元升银卡，满5000元升金卡，满20000元升钻石，等级越高积分倍率越高。"},
                {"发票说明", "财务",
                        "本店支持开具电子普通发票和增值税专用发票。"
                        + "电子普通发票在下单时填写抬头和税号，发货后3个工作日内发送到预留邮箱。"
                        + "增值税专用发票需要提供营业执照、开户许可证等资料，审核通过后5个工作日内开具。"
                        + "发票金额为实付金额，不含优惠券和积分抵扣部分。"}
        };
        String insertDoc = "insert into kb_document(title, category, file_name, content, chunk_count, uploader_id) "
                + "values(?,?,?,?,?,1)";
        String insertChunk = "insert into kb_chunk(doc_id, seq, content) values(?,?,?)";
        try (Connection c = getConnection();
             PreparedStatement d = c.prepareStatement(insertDoc, Statement.RETURN_GENERATED_KEYS);
             PreparedStatement k = c.prepareStatement(insertChunk)) {
            for (String[] doc : docs) {
                List<String> chunks = splitChunks(doc[2], 120);
                d.setString(1, doc[0]);
                d.setString(2, doc[1]);
                d.setString(3, doc[0] + ".txt");
                d.setString(4, doc[2]);
                d.setInt(5, chunks.size());
                d.executeUpdate();
                long docId;
                try (ResultSet keys = d.getGeneratedKeys()) {
                    keys.next();
                    docId = keys.getLong(1);
                }
                for (int i = 0; i < chunks.size(); i++) {
                    k.setLong(1, docId);
                    k.setInt(2, i + 1);
                    k.setString(3, chunks.get(i));
                    k.addBatch();
                }
                k.executeBatch();
            }
        }
    }

    /** 按长度切片，尽量在句号/换行处断开，保证切出来的片段语义完整。 */
    public static List<String> splitChunks(String text, int size) {
        List<String> out = new ArrayList<String>();
        if (text == null) {
            return out;
        }
        String t = text.replace("\r", "").trim();
        int i = 0;
        while (i < t.length()) {
            int end = Math.min(t.length(), i + size);
            if (end < t.length()) {
                int p = -1;
                for (int k = end; k < Math.min(end + 30, t.length()); k++) {
                    char ch = t.charAt(k);
                    if (ch == '。' || ch == '！' || ch == '？' || ch == '\n' || ch == '；') {
                        p = k + 1;
                        break;
                    }
                }
                if (p > 0) {
                    end = p;
                }
            }
            String piece = t.substring(i, end).trim();
            if (!piece.isEmpty()) {
                out.add(piece);
            }
            i = end;
        }
        return out;
    }

    public static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}