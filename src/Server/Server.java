package Server;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.*;

import Model.*;
import Parser.Parser;


public class Server {
    private final int port;                              // Порт
    private static final int thread_pool_size = 10;      // Размер пула потоков

    // Ответ клиенту в текстовом виде
    private static final String body = "Запрос получен сервером";

    //Конструктор сервера
    public Server(int port) {
        this.port = port;
    }

    //Метод обработки взаимодействия с клиентом
    private void handleClient(Socket clientSocket) {

        // Обеспечивает автоматическое закрытие clientSocket и потоков ввода/вывода
        try (clientSocket;
             BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream())); //читает символы
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(clientSocket.getOutputStream(), "UTF-8"))) {

            String requestLine = in.readLine();
            if (requestLine == null || requestLine.isEmpty()) {
                return;
            }
            System.out.println("======================================================================================");
            System.out.println("\nЗапрос: " + requestLine);

            // Чтение всех заголовков до пустой строки
            String headerLine;
            int contentLength = 0; //Размер тела запроса


            //Пока не встретится пустая строка
            while ((headerLine = in.readLine()) != null && !headerLine.isEmpty()) {
                System.out.println("Заголовок: " + headerLine);

                //Нахождение размера тела запроса в байтах
                if (headerLine.toLowerCase().startsWith("content-length:")) {

                    //1. определяем длину подстроки "content-length:" (в символах) в строке заголовка
                    //2. возвращаем строку начина со следующего символа после "content-length:"
                    //3. удаляем пробелы, превращаем в число
                    contentLength = Integer.parseInt(headerLine.substring("content-length:".length()).trim());
                }
            }

            //Чтение тела запроса, если оно есть
            String requestBody = "";
            if (contentLength > 0) {
                char[] bodyChars = new char[contentLength]; //массив символов для чтения тела запроса
                int charsRead = in.read(bodyChars, 0, contentLength); //фактическое число символов, прочитанных в bodyChars (читаем максимум contentLength байт)
                requestBody = new String(bodyChars, 0, charsRead); //создание строки из прочитанных символов
                //System.out.println("Тело запроса (XML): " + requestBody);
            }

            Transaction transaction = null;
            //Парсинг XML, создание объектов
            try {
                //System.out.println("\nПАРСИНГ XML");
                transaction = Parser.parseTransaction(requestBody);

                //Вывод информации о распарсенной транзакции
                //Parser.printTransaction(transaction);


            } catch (Exception e) {
                System.out.println("Ошибка при парсинге: " + e.getMessage());
                //e.printStackTrace();
            }

            if (transaction == null) {
                throw new RuntimeException("Транзакция пуста");
            }

            //Верификация распарсенной транзакции
            System.out.println("\n---------Проверка полей, полученной транзакции---------");
            boolean verified = Verifier.verifyTransaction(transaction);
            if (verified) {
                transaction.setStatus("Processed");
                transaction.setComment("Транзакция в обработке");

                System.out.println("\nТранзакция корректна");
                System.out.println();

            } else {
                transaction.setStatus("Rejected");
                transaction.setComment("Транзакция не корректна");
                System.out.println("Транзакция не корректна");
            }

            // Сохранение транзакции в БД
            System.out.println("\n-------------Сохранение транзакции-------------");
            boolean saved = false;
            try (DBHandler dbHandler = new DBHandler()) {
                saved = dbHandler.saveFullTransaction(transaction);
                if (saved) {
                    System.out.println("Транзакция успешно сохранена в БД");
                } else {
                    System.out.println("Ошибка при сохранении транзакции в БД");
                }
            } catch (Exception e) {
                System.err.println("Ошибка при работе с БД: " + e.getMessage());
            }

            // Переменные для ответа
            String httpStatus;
            String responseBody;

            //Проверка транзакции по правилам
            if (verified) {
                System.out.println("\n---------Проверка транзакции по правилам---------");
                //Список причин отклонения транзакции
                List<String> rejectionReasons = new ArrayList<>();

                // Проверка транзакции по правилам (+ список для причин блокировки)
                boolean rulesCheck = Rules.checkTransaction(transaction, rejectionReasons);

                // Установка статуса транзакции на основе проверок
                if (rulesCheck) {
                    transaction.setStatus("Approved");
                    transaction.setFraud(0);
                    transaction.setComment("Транзакция одобрена");

                    httpStatus = "200 OK";
                    responseBody = "Approved";
                } else {
                    transaction.setStatus("Blocked");
                    transaction.setFraud(1);
                    transaction.setComment(String.join("; ", rejectionReasons));

                    httpStatus = "403 Forbidden";
                    responseBody = "Blocked";
                }

                //Обновление данных транзакции в БД после обработки
                System.out.println("\n---------Обновление данных транзакции---------");
                boolean updated = false;
                try (DBHandler dbHandler = new DBHandler()) {
                    updated = dbHandler.updateTransaction(transaction);
                    if (updated) {
                        System.out.println("Информация о транзакции успешно обновлена\n");
                    } else {
                        System.out.println("Ошибка при обновлении");
                    }
                } catch (Exception e) {
                    System.err.println("Ошибка при работе с БД: " + e.getMessage());
                }
            } else{
                httpStatus = "400 Bad Request";
                responseBody = "Rejected: Verification failed";
            }


            // Формирование HTTP ответа
            out.write("HTTP/1.1 " + httpStatus + "\r\n");
            out.write("Server: Custom Server\r\n");
            out.write("Content-Type: text/plain; charset=UTF-8\r\n");
            out.write("Content-Length: " + responseBody.getBytes("UTF-8").length + "\r\n");
            out.write("Connection: close\r\n");  //Закрытие соединения после ответа
            out.write("\r\n");
            out.write(body);
            out.flush();

            System.out.println("Ответ отправлен клиенту");

        } catch (IOException e) {
            System.out.println("Ошибка при обработке клиента: " + e.getMessage());
        }
    }

    //Запуск сервера, принятие подключений клиентов
    public void start() throws IOException {

        System.out.println("Сервер запущен");

        //try-with-resources
        //Обеспечивает автоматическое закрытие ServerSocket и ExecutorService при завершении блока try или ошибке
        try (ServerSocket serverSocket = new ServerSocket(port);
             ExecutorService threadPool = Executors.newFixedThreadPool(thread_pool_size)) {

            // Бесконечный цикл ожидания подключений
            while (true) {
                //Принятие нового подключение (блокирует выполнение до установки соединения)
                Socket clientSocket = serverSocket.accept();

                // Отправка задачи обработки клиента в пул потоков
                threadPool.execute(() -> handleClient(clientSocket));
            }
        }

    }

    public static void main(String[] args) {
        int port = 8080; //Порт
        try {
            Server server = new Server(port);
            server.start();
        } catch (IOException e) {
            System.err.println("Ошибка при запуске сервера " + port + ": " + e.getMessage());
        }
    }
}


