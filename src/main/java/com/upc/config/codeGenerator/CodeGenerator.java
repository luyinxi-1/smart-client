package com.upc.config.codeGenerator;

/**
 * 代码生成器的主启动类。注意: 使用后要更改配置，以防生成的表被覆盖
 *
 * @author xth
 */
public class CodeGenerator {

    public static void main(String[] args) {
//        作者信息
        String author = "xxx";

//        modular 模块名
        String modularName = "materials";

//        表名
        String[] tables = {
                "teaching_materials",
        };

        new CodeGeneratorConfig(author, modularName, tables).generate();
    }
}
