/*用户登录与权限管理系统
 管理员账号：admin    密码：123456
 普通用户账号：user1   密码：123456
*/
//TIP 要<b>运行</b>代码，请按 <shortcut actionId="Run"/> 或
// 点击装订区域中的 <icon src="AllIcons.Actions.Execute"/> 图标。

import java.util.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// 自定义权限不足异常
class PermissionDeniedException extends Exception {
    public PermissionDeniedException() {
        super("权限不足，无法访问该功能模块！");
    }

    public PermissionDeniedException(String message) {
        super(message);
    }
}

// 用户实体类
class User
{
    private String username;
    private String password;
    private String role;
    private LocalDateTime createTime;
    private String status;

    public User() {
        this.createTime = LocalDateTime.now();
        this.status = "正常";
    }

    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.createTime = LocalDateTime.now();
        this.status = "正常";
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return username + "|" + password + "|" + role + "|" + createTime.format(formatter) + "|" + status;
    }

    public static User fromString(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\|");
        if (parts.length >= 3) {
            User user = new User();
            user.setUsername(parts[0]);
            user.setPassword(parts[1]);
            user.setRole(parts[2]);
            if (parts.length >= 5) {
                user.setStatus(parts[4]);
            }
            return user;
        }
        return null;
    }
}

// 操作日志实体
class OperationLog
{
    private LocalDateTime operateTime;
    private String username;
    private String operateType;
    private String operateResult;
    private String operateDetail;

    public OperationLog(String username, String operateType, String operateResult, String operateDetail) {
        this.operateTime = LocalDateTime.now();
        this.username = username;
        this.operateType = operateType;
        this.operateResult = operateResult;
        this.operateDetail = operateDetail;
    }

    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return "[" + operateTime.format(formatter) + "]  用户：" + username +
                "  操作：" + operateType +
                "  结果：" + operateResult +
                "  详情：" + operateDetail;
    }

    public void saveToFile() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter("system_log.log", true))) {
            bw.write(this.toString());
            bw.newLine();
        } catch (IOException e) {
            System.out.println("日志写入失败：" + e.getMessage());
        }
    }
}

// 权限服务接口
interface PermissionService
{
    boolean checkPermission(String functionCode) throws PermissionDeniedException;
    String getRoleName();
}

// 管理员权限实现
class AdminPermission implements PermissionService
{
    @Override
    public boolean checkPermission(String functionCode) throws PermissionDeniedException {
        return true;
    }

    @Override
    public String getRoleName() {
        return "系统管理员";
    }
}

// 普通用户权限实现
class NormalUserPermission implements PermissionService
{
    @Override
    public boolean checkPermission(String functionCode) throws PermissionDeniedException {
        if ("QUERY".equals(functionCode) || "LOGOUT".equals(functionCode) || "VIEW_SELF".equals(functionCode) || "UPDATE_PWD".equals(functionCode)) {
            return true;
        }
        throw new PermissionDeniedException();
    }

    @Override
    public String getRoleName() {
        return "普通用户";
    }
}

// 用户业务管理类
class UserManager
{
    private Map<String, User> userMap;
    private List<OperationLog> logList;

    public UserManager() {
        userMap = new HashMap<>();
        logList = new ArrayList<>();
        initDefaultUser();
        loadUserData();
    }

    private void initDefaultUser() {
        User admin = new User("admin", "123456", "ADMIN");
        User user1 = new User("user1", "123456", "USER");
        userMap.put(admin.getUsername(), admin);
        userMap.put(user1.getUsername(), user1);
    }

    public User login(String username, String password)
    {
        User user = userMap.get(username);
        if (user != null && user.getPassword().equals(password))
        {
            if ("禁用".equals(user.getStatus()))
            {
                addLog(username, "用户登录", "失败", "账号已被管理员禁用");
                return null;
            }
            addLog(username, "用户登录", "成功", "账号密码验证通过");
            return user;
        }
        addLog(username, "用户登录", "失败", "用户名或密码错误");
        return null;
    }

    public boolean addUser(User user)
    {
        if (userMap.containsKey(user.getUsername()))
        {
            addLog("system", "添加用户", "失败", "用户" + user.getUsername() + "已存在");
            return false;
        }
        userMap.put(user.getUsername(), user);
        addLog("system", "添加用户", "成功", "成功创建用户：" + user.getUsername());
        return true;
    }

    public boolean deleteUser(String username)
            {
        if ("admin".equals(username))
        {
            addLog("system", "删除用户", "失败", "禁止删除管理员账号");
            return false;
        }
        if (userMap.containsKey(username))
        {
            userMap.remove(username);
            addLog("system", "删除用户", "成功", "删除用户：" + username);
            return true;
        }
        addLog("system", "删除用户", "失败", "用户" + username + "不存在");
        return false;
    }

    public boolean updateUserStatus(String username, String status) {
        User user = userMap.get(username);
        if (user == null) {
            addLog("system", "状态修改", "失败", "用户不存在");
            return false;
        }
        if ("admin".equals(username)) {
            addLog("system", "状态修改", "失败", "管理员账号无法禁用");
            return false;
        }
        user.setStatus(status);
        addLog("system", "状态修改", "成功", "用户" + username + "状态已修改为：" + status);
        return true;
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(userMap.values());
    }

    public User getUserByUsername(String username) {
        return userMap.get(username);
    }

    public void addLog(String username, String type, String result, String detail) {
        OperationLog log = new OperationLog(username, type, result, detail);
        logList.add(log);
        log.saveToFile();
    }

    public void loadUserData()
    {
        File file = new File("user_data.dat");
        if (!file.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                User user = User.fromString(line);
                if (user != null) {
                    userMap.put(user.getUsername(), user);
                }
            }
        } catch (IOException e)
        {
            System.out.println("用户数据加载失败：" + e.getMessage());
        }
    }

    public void saveUserData()
    {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter("user_data.dat"))) {
            for (User user : userMap.values()) {
                bw.write(user.toString());
                bw.newLine();
            }
        } catch (IOException e) {
            System.out.println("用户数据保存失败：" + e.getMessage());
        }
    }
}

// 系统主类
class UserPermissionSystem
{
    private static User currentUser;
    private static PermissionService permissionService;
    private static UserManager userManager = new UserManager();
    private static Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            userManager.saveUserData();
            System.out.println("\n系统已安全退出，所有数据已保存至本地文件");
        }));

        System.out.println("======================================================================");
        System.out.println("                       用户登录与权限管理系统");
        System.out.println("======================================================================");
        showLoginMenu();
    }

    private static void showLoginMenu()
    {
        while (currentUser == null) {
            System.out.println("\n======================================");
            System.out.println("                 登录界面");
            System.out.println("======================================");
            System.out.println("  1. 用户登录");
            System.out.println("  0. 退出系统");
            System.out.println("======================================");
            System.out.print("  请输入操作编号：");
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    doLogin();
                    break;
                case "0":
                    System.out.println("\n感谢使用本系统，再见！");
                    System.exit(0);
                    break;
                default:
                    System.out.println("\n输入无效，请重新选择正确的操作编号！");
            }
        }
        showMainMenu();
    }

    private static void doLogin()
    {
        System.out.println("\n======================================");
        System.out.print("  请输入用户名：");
        String username = scanner.nextLine().trim();
        System.out.print("  请输入密码：");
        String password = scanner.nextLine().trim();

        User user = userManager.login(username, password);
        if (user != null) {
            currentUser = user;
            if ("ADMIN".equals(user.getRole())) {
                permissionService = new AdminPermission();
            } else {
                permissionService = new NormalUserPermission();
            }
            System.out.println("\n  登录成功！欢迎您：" + permissionService.getRoleName() + " —— " + username);
        } else {
            System.out.println("\n  登录失败：用户名或密码错误，或账号已被禁用！");
        }
    }

    private static void showMainMenu()
    {
        while (true) {
            System.out.println("\n======================================");
            System.out.println("                 主菜单");
            System.out.println(" 当前登录：" + currentUser.getUsername() + "（" + permissionService.getRoleName() + "）");
            System.out.println("======================================");
            System.out.println("  1. 用户管理");
            System.out.println("  2. 用户信息查询");
            System.out.println("  3. 修改个人密码");
            System.out.println("  4. 查看个人信息");
            System.out.println("  5. 退出当前登录");
            System.out.println("  0. 关闭系统");
            System.out.println("======================================");
            System.out.print("  请选择功能：");
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        permissionService.checkPermission("USER_MANAGE");
                        userManageMenu();
                        break;
                    case "5":
                        userManager.addLog(currentUser.getUsername(), "退出登录", "成功", "用户主动退出登录");
                        currentUser = null;
                        permissionService = null;
                        System.out.println("\n  已成功退出登录！");
                        showLoginMenu();
                        return;
                    case "0":
                        userManager.addLog(currentUser.getUsername(), "关闭系统", "正常关闭", "用户执行系统关闭操作");
                        System.out.println("\n  系统正在关闭，请稍候...");
                        System.exit(0);
                        break;
                    default:
                        System.out.println("\n  无效选项，请重新输入正确的功能编号！");
                }
            } catch (PermissionDeniedException e) {
                System.out.println("\n  操作失败：" + e.getMessage());
            }
        }
    }

    private static void userManageMenu()
    {
        while (true) {
            System.out.println("\n======================================");
            System.out.println("               用户管理");
            System.out.println("======================================");
            System.out.println("  1. 添加新用户");
            System.out.println("  2. 删除用户");
            System.out.println("  3. 查看全部用户");
            System.out.println("  4. 修改用户状态");
            System.out.println("  0. 返回主菜单");
            System.out.println("======================================");
            System.out.print("  请选择：");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    addUserMenu();
                    break;

                case "0":
                    return;
                default:
                    System.out.println("\n  输入无效，请重新选择！");
            }
        }
    }

    private static void addUserMenu()
    {
        System.out.println("\n======================================");
        System.out.println("               添加用户");
        System.out.println("======================================");
        System.out.print("  输入新用户名：");
        String username = scanner.nextLine().trim();
        if (username.isEmpty()) {
            System.out.println("\n  用户名不能为空！");
            return;
        }
        System.out.print("  输入密码：");
        String password = scanner.nextLine().trim();
        System.out.print("  输入角色（ADMIN/USER）：");
        String role = scanner.nextLine().trim().toUpperCase();

        if (!"ADMIN".equals(role) && !"USER".equals(role)) {
            System.out.println("\n  角色输入错误！只能是 ADMIN 或 USER");
            return;
        }

        User user = new User(username, password, role);
        if (userManager.addUser(user)) {
            System.out.println("\n  用户添加成功！");
        } else {
            System.out.println("\n  用户已存在，添加失败！");
        }
    }

    private static void deleteUserMenu()
    {
        System.out.println("\n======================================");
        System.out.println("               删除用户");
        System.out.println("======================================");
        System.out.print("  输入要删除的用户名：");
        String username = scanner.nextLine().trim();
        if (userManager.deleteUser(username)) {
            System.out.println("\n  用户删除成功！");
        } else {
            System.out.println("\n  删除失败：用户不存在或无法删除管理员！");
        }
    }

    private static void updateUserStatusMenu()
    {
        System.out.println("\n======================================");
        System.out.println("             修改用户状态");
        System.out.println("======================================");
        System.out.print("  输入用户名：");
        String username = scanner.nextLine().trim();
        System.out.print("  输入新状态（正常/禁用）：");
        String status = scanner.nextLine().trim();
        if (userManager.updateUserStatus(username, status)) {
            System.out.println("\n  状态修改成功！");
        } else {
            System.out.println("\n  状态修改失败！");
        }
    }

    private static void queryUserMenu()
    {
        System.out.println("\n======================================");
        System.out.println("               用户查询");
        System.out.println("======================================");
        System.out.print("  输入要查询的用户名：");
        String username = scanner.nextLine().trim();
        List<User> users = userManager.getAllUsers();
        boolean found = false;
        System.out.println("\n  查询结果：");
        for (User u : users) {
            if (u.getUsername().contains(username)) {
                System.out.println("  用户名：" + u.getUsername() + "  角色：" + u.getRole() + "  状态：" + u.getStatus());
                found = true;
            }
        }
        if (!found) {
            System.out.println("  未找到匹配的用户信息");
        }
        userManager.addLog(currentUser.getUsername(), "用户查询", "成功", "查询关键字：" + username);
    }

    private static void showAllUsers()
    {
        System.out.println("\n======================================");
        System.out.println("               全部用户");
        System.out.println("======================================");
        List<User> users = userManager.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("  暂无用户数据");
            return;
        }
        for (int i = 0; i < users.size(); i++)
        {
            User u = users.get(i);
            System.out.println("  " + (i + 1) + ". 用户名：" + u.getUsername() +
                    "  权限：" + u.getRole() +
                    "  状态：" + u.getStatus());
        }
        System.out.println("\n  总计：" + users.size() + " 个用户");
    }

    private static void showSelfInfo()
    {
        System.out.println("\n======================================");
        System.out.println("               个人信息");
        System.out.println("======================================");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        System.out.println("  用户名：" + currentUser.getUsername());
        System.out.println("  角色：" + ("ADMIN".equals(currentUser.getRole()) ? "系统管理员" : "普通用户"));
        System.out.println("  状态：" + currentUser.getStatus());
        System.out.println("  创建时间：" + currentUser.getCreateTime().format(formatter));
        userManager.addLog(currentUser.getUsername(), "查看个人信息", "成功", "查看自身资料");
    }

    private static void updatePassword()
    {
        System.out.println("\n======================================");
        System.out.println("               修改密码");
        System.out.println("======================================");
        System.out.print("  请输入原密码：");
        String oldPwd = scanner.nextLine().trim();
        if (!oldPwd.equals(currentUser.getPassword())) {
            System.out.println("\n  原密码错误！修改失败");
            userManager.addLog(currentUser.getUsername(), "修改密码", "失败", "原密码验证失败");
            return;
        }

        System.out.print("  请输入新密码：");
        String newPwd = scanner.nextLine().trim();
        System.out.print("  请确认新密码：");
        String confirmPwd = scanner.nextLine().trim();

        if (newPwd.isEmpty())
        {
            System.out.println("\n  新密码不能为空！");
            userManager.addLog(currentUser.getUsername(), "修改密码", "失败", "密码为空");
            return;
        }

        if (!newPwd.equals(confirmPwd))
        {
            System.out.println("\n  两次密码输入不一致！");
            userManager.addLog(currentUser.getUsername(), "修改密码", "失败", "两次输入不一致");
            return;
        }

        currentUser.setPassword(newPwd);
        userManager.saveUserData();
        System.out.println("\n  密码修改成功！请牢记新密码。");
        userManager.addLog(currentUser.getUsername(), "修改密码", "成功", "密码已更新");
    }

}
