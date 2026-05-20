# Custom FTP Client

Welcome to my custom FTP client! This is a project I did as an assignment for the course **Computer Network 2**.

---

## PREREQUISITE

* **JDK:** You must have JDK (Java Development Kit) `jdk-25.0.3+9 (LTS)` installed.
* **Operating System:** The program supports only Linux, Mac, or any OS that uses the file separator `/`.

---

## HOW TO RUN THIS PROJECT

### 1. Run JAR file
In the project folder, the JAR file can be found in: `ftpclientofkhai/target/ftpclientofkhai-1.0.jar`. 

Please copy the **ABSOLUTE** path to this JAR and run the command below:

```bash
java --module-path path/to/your/javafx/lib --add-modules javafx.controls,javafx.fxml --enable-native-access=javafx.graphics -cp path/to/yourfile.jar com.ftpclient.fxml.App
```
* **NOTE:** JavaFX is required for this to work. You should download JavaFX 25.0.3 LTS [here](https://gluonhq.com/products/javafx/).

### 2. Run pom.xml
If you do not have JavaFX already installed, you can run the program as below:

In the project folder, copy the **ABSOLUTE** path of pom.xml and run:
```bash
mvn javafx:run -f “/path/to/ftpclientofkhai/pom.xml”
```

I confirm that this submission is my own work. I did not copy code from AI tools, classmates, or online repositories.


