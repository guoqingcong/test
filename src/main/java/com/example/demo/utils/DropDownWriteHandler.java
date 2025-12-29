package com.example.demo.utils;

import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteWorkbookHolder;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;

import java.util.HashMap;
import java.util.Map;

public class DropDownWriteHandler implements SheetWriteHandler {

    private final Map<Integer, String[]> dropDownMap;

    public DropDownWriteHandler(Map<Integer, String[]> dropDownMap) {
        this.dropDownMap = dropDownMap;
    }

    @Override
    public void afterSheetCreate(WriteWorkbookHolder writeWorkbookHolder, WriteSheetHolder writeSheetHolder) {
        Sheet sheet = writeSheetHolder.getSheet();
        DataValidationHelper helper = sheet.getDataValidationHelper();

        // 遍历需要设置下拉的列
        dropDownMap.forEach((index, options) -> {
            // 设置生效范围：第2行到第1000行，指定列
            CellRangeAddressList rangeList = new CellRangeAddressList(1, 1000, index, index);
            // 创建下拉限制
            DataValidationConstraint constraint = helper.createExplicitListConstraint(options);
            DataValidation validation = helper.createValidation(constraint, rangeList);

            // 阻止输入非法数据（严格限制）
            validation.setErrorStyle(DataValidation.ErrorStyle.STOP);
            validation.setShowErrorBox(true);
            validation.createErrorBox("错误", "请从下拉列表中选择有效的值！");

            sheet.addValidationData(validation);
        });
    }
}
