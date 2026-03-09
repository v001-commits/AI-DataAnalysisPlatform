package com.v001.springbootinit.utils;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import com.alibaba.fastjson.JSON;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;


/**
 * Ultra类，实现与星火API的交互对话功能
 */
public class Ultra {
    // API请求头信息，包含认证token
    public static String header = "Authorization: Bearer jIVoAEsaTopFHghEpWqd:jqaceoYdfdqOTZQGJmtH"; // 注意此处替换自己的key和secret
    // Gson对象，用于JSON序列化和反序列化
    public static Gson gson = new Gson();

    // 历史对话列表，存储用户和助手的对话内容
//    public static List<RoleContent> historyList = new ArrayList<>();

    public static String doChart(String message) {
        // 用户ID
        String userId = "10284711用户";

        try {
            // API请求URL
            String url = "https://spark-api-open.xf-yun.com/v1/chat/completions";
            // 创建最外层的JSON对象
            JSONObject jsonObject = new JSONObject();
            // 设置用户ID
            jsonObject.put("user", userId);
            // 设置模型版本
            jsonObject.put("model", "4.0Ultra");
            // 创建messages数组，用于存储对话历史
            JSONArray messagesArray = new JSONArray();
            // 创建单个消息的JSON对象
//                System.out.print("我：");
            // 获取用户输入
               /* Scanner scanner = new Scanner(System.in);
                String tempQuestion = scanner.nextLine();*/
            String tempQuestion = message;
            // System.err.println(tempQuestion);
            // 历史信息获取，如果有则携带
               /* if (historyList.size() > 0) {
                    for (RoleContent tempRoleContent : historyList) {
                        messagesArray.add(JSON.toJSON(tempRoleContent));
                    }
                }*/
            // 拼接最新问题
            RoleContent roleContent = new RoleContent();
            roleContent.role = "user";
            roleContent.content = tempQuestion;
            messagesArray.add(JSON.toJSON(roleContent));
//                historyList.add(roleContent);

            // 将messages数组添加到最外层的JSON对象中
            jsonObject.put("messages", messagesArray);
            // 设置stream属性为true
            jsonObject.put("stream", false);
            jsonObject.put("max_tokens", 8192);
            jsonObject.put("temperature", 0.1);
            // System.err.println(jsonObject);


            // 创建URL对象，用于指定请求的URL地址
            URL obj = new URL(url);
            // 打开一个到URL的连接，并将其转换为HttpURLConnection对象
            HttpURLConnection con = (HttpURLConnection) obj.openConnection();
            // 设置请求方法为POST
            con.setRequestMethod("POST");
            // 设置请求内容类型为JSON格式
            con.setRequestProperty("Content-Type", "application/json");
            // 设置请求头中的Authorization字段，用于身份验证
            con.setRequestProperty("Authorization", header);
            // 允许输出，即可以向服务器发送数据
            con.setDoOutput(true);

            // 获取输出流，用于向服务器发送请求体数据
            OutputStream os = con.getOutputStream();
            // 将JSON对象转换为字符串并写入输出流
            os.write(jsonObject.toString().getBytes());
            // 刷新输出流，确保所有数据都被发送
            os.flush();
            // 关闭输出流
            os.close();

            // 获取服务器的响应码
            int responseCode = con.getResponseCode();
            // System.out.println("Response Code : " + responseCode);

            // 创建缓冲读取器，用于读取服务器的响应数据
            BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));
            String inputLine;
            // 创建StringBuilder对象，用于构建响应字符串
            StringBuilder response = new StringBuilder();


            // 循环读取服务器的响应数据，直到读取完所有行
            while ((inputLine = in.readLine()) != null) {
                // 将读取的行追加到响应字符串中
                response.append(inputLine);
                // System.out.println(inputLine);
                // 使用Gson库解析JSON响应数据
                JsonParse jsonParse = gson.fromJson(inputLine, JsonParse.class);
                // 获取解析后的choices列表
                List<Choices> choicesList = jsonParse.choices;
                // 遍历choices列表
                for (Choices tempChoices : choicesList) {
                    // 打印星火助手的回复内容
                    return tempChoices.message.content;
//                        System.out.println("星火：" + tempChoices.message.content);
                    //将回复内容拼接

                        /*// 创建角色内容对象
                        RoleContent tempRoleContent = new RoleContent();
                        // 设置角色为assistant（助手）
                        tempRoleContent.setRole("assistant");
                        // 设置内容为星火助手的回复
                        tempRoleContent.setContent(tempChoices.message.content);
                        // 将角色内容添加到历史记录列表中
//                        historyList.add(roleContent);*/
                }
            }
            // 关闭输入流
            in.close();
        } catch (Exception e) {
            // 打印异常堆栈信息
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 主方法，程序入口
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {

        System.out.println(doChart("1+1=?"));
    }

    /**
     * 静态内部类 JsonParse，用于表示JSON解析后的数据结构
     */
    static class JsonParse {
        // Choices类型的列表，用于存储解析后的选择项数据
        List<Choices> choices;
    }

    /**
     * 内部静态类 Choices，用于存储选择相关的信息
     */
    static class Choices {
        // 消息对象，用于存储具体的选择内容
        Message message;
    }

    /**
     * 静态内部类Message，用于存储消息内容
     */
    static class Message {
        String content; // 消息内容，用于存储字符串类型的信息
    }

    /**
     * 角色内容类，用于存储角色和对应的对话内容
     * 这是一个静态内部类，包含角色(role)和内容(content)两个字段
     */
    static class RoleContent {
        // 角色名称，用于标识对话的角色
        String role;
        // 对话内容，存储角色说的话或提供的信息
        String content;

        /**
         * 获取角色名称
         *
         * @return 返回角色名称字符串
         */
        public String getRole() {
            return role;
        }

        /**
         * 设置角色名称
         *
         * @param role 要设置的角色名称字符串
         */
        public void setRole(String role) {
            this.role = role;
        }

        /**
         * 获取对话内容
         *
         * @return 返回对话内容字符串
         */
        public String getContent() {
            return content;
        }

        /**
         * 设置对话内容
         *
         * @param content 要设置的对话内容字符串
         */
        public void setContent(String content) {
            this.content = content;
        }
    }
}
