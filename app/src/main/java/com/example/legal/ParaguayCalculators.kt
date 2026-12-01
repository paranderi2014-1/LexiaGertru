package com.example.legal

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class DeadlineCalculationResult(
    val startDateFormatted: String,
    val dueDateFormatted: String,
    val dueEpochMillis: Long,
    val businessDaysCounted: Int,
    val skippedDaysDetail: List<String>
)

data class LaborLiquidationResult(
    val preavisoDays: Int,
    val preavisoAmountGs: Long,
    val indemnizacionDays: Int,
    val indemnizacionAmountGs: Long,
    val aguinaldoProporcionalGs: Long,
    val vacacionesProporcionalesGs: Long,
    val totalGs: Long,
    val legalSummary: String
)

data class HonorariosResult(
    val minPercent: Int,
    val maxPercent: Int,
    val minAmountGs: Long,
    val maxAmountGs: Long,
    val suggestedMidGs: Long,
    val legalBasis: String
)

object ParaguayCalculators {
    private val pyLocale = Locale("es", "PY")
    private val dateFormatter = SimpleDateFormat("EEE dd/MM/yyyy", pyLocale)
    private val currencyFormatter = NumberFormat.getNumberInstance(pyLocale)

    // Feriados nacionales fijos de la República del Paraguay (MM-dd)
    private val fixedHolidays = mapOf(
        "01-01" to "Año Nuevo",
        "03-01" to "Día de los Héroes",
        "05-01" to "Día del Trabajador",
        "05-14" to "Independencia Nacional",
        "05-15" to "Independencia Nacional",
        "06-12" to "Paz del Chaco",
        "08-15" to "Fundación de Asunción",
        "09-29" to "Batalla de Boquerón",
        "12-08" to "Virgen de Caacupé",
        "12-25" to "Navidad"
    )

    fun formatGs(amount: Long): String = "Gs. ${currencyFormatter.format(amount)}"

    /**
     * Calcula plazos procesales paraguayos por días hábiles judiciales (Art. 145-147 CPC).
     * Empieza a computar desde el día siguiente a la notificación.
     */
    fun calculateBusinessDeadline(
        notificationEpochMillis: Long,
        businessDays: Int,
        includeJanuaryJudicialRecess: Boolean = false
    ): DeadlineCalculationResult {
        val safeDays = businessDays.coerceIn(1, 180)
        val cal = Calendar.getInstance().apply {
            timeInMillis = notificationEpochMillis
            set(Calendar.HOUR_OF_DAY, 13)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startFormatted = dateFormatter.format(Date(cal.timeInMillis))
        val skipped = mutableListOf<String>()
        var counted = 0

        while (counted < safeDays) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val mmDd = String.format(Locale.US, "%02d-%02d", month, day)

            when {
                dow == Calendar.SATURDAY || dow == Calendar.SUNDAY -> {
                    skipped.add("${dateFormatter.format(Date(cal.timeInMillis))} (Fin de semana)")
                }
                fixedHolidays.containsKey(mmDd) -> {
                    skipped.add("${dateFormatter.format(Date(cal.timeInMillis))} (${fixedHolidays[mmDd]})")
                }
                includeJanuaryJudicialRecess && month == 1 -> {
                    skipped.add("${dateFormatter.format(Date(cal.timeInMillis))} (Feria Judicial CSJ)")
                }
                else -> counted++
            }
        }

        val dueFormatted = dateFormatter.format(Date(cal.timeInMillis))
        return DeadlineCalculationResult(
            startDateFormatted = startFormatted,
            dueDateFormatted = dueFormatted,
            dueEpochMillis = cal.timeInMillis,
            businessDaysCounted = counted,
            skippedDaysDetail = skipped
        )
    }

    /**
     * Liquidación laboral conforme al Código del Trabajo del Paraguay (Ley N° 213/93).
     */
    fun calculateLaborLiquidation(
        monthlySalaryGs: Long,
        yearsWorked: Int,
        extraMonths: Int,
        preavisoGiven: Boolean,
        pendingVacationDays: Int,
        monthsWorkedInCurrentYear: Int
    ): LaborLiquidationResult {
        val dailySalary = monthlySalaryGs.toDouble() / 30.0
        val effectiveYears = yearsWorked + if (extraMonths > 6) 1 else 0

        val preavisoDays = when {
            preavisoGiven -> 0
            yearsWorked < 1 -> 30
            yearsWorked < 5 -> 45
            yearsWorked < 10 -> 60
            else -> 90
        }
        val preavisoAmount = (dailySalary * preavisoDays).roundToLong()

        // Art. 91 CT: 15 salarios diarios por cada año de servicio o fracción > 6 meses
        val indemnizacionDays = effectiveYears.coerceAtLeast(1) * 15
        val indemnizacionAmount = (dailySalary * indemnizacionDays).roundToLong()

        // Art. 243 CT: Aguinaldo proporcional = (Salario mensual * meses trabajados en el año) / 12
        val safeMonthsYear = monthsWorkedInCurrentYear.coerceIn(1, 12)
        val aguinaldo = ((monthlySalaryGs.toDouble() * safeMonthsYear) / 12.0).roundToLong()

        // Art. 218 CT: Vacaciones pendientes
        val vacaciones = (dailySalary * pendingVacationDays.coerceIn(0, 30)).roundToLong()

        val total = preavisoAmount + indemnizacionAmount + aguinaldo + vacaciones
        return LaborLiquidationResult(
            preavisoDays = preavisoDays,
            preavisoAmountGs = preavisoAmount,
            indemnizacionDays = indemnizacionDays,
            indemnizacionAmountGs = indemnizacionAmount,
            aguinaldoProporcionalGs = aguinaldo,
            vacacionesProporcionalesGs = vacaciones,
            totalGs = total,
            legalSummary = "Cálculo referencial según Arts. 87, 91, 218 y 243 de la Ley N° 213/93 (Código del Trabajo)."
        )
    }

    /**
     * Estimación de honorarios profesionales conforme a la Ley N° 1376/88 (Arancel de Abogados).
     */
    fun calculateHonorarios(
        juicioAmountGs: Long,
        procesoType: String
    ): HonorariosResult {
        val (minPct, maxPct, basis) = when (procesoType) {
            "Juicio Ordinario Civil" -> Triple(10, 20, "Art. 32 Ley 1376/88 (Escala ordinaria 10% a 20%)")
            "Juicio Ejecutivo / Cobro" -> Triple(8, 15, "Art. 37 Ley 1376/88 (Juicio ejecutivo)")
            "Sucesión" -> Triple(7, 15, "Art. 46 Ley 1376/88 (Sobre acervo hereditario)")
            else -> Triple(5, 18, "Art. 21 y 32 Ley 1376/88 (Regulación general 5% a 20%)")
        }
        val minVal = ((juicioAmountGs.toDouble() * minPct) / 100.0).roundToLong()
        val maxVal = ((juicioAmountGs.toDouble() * maxPct) / 100.0).roundToLong()
        return HonorariosResult(
            minPercent = minPct,
            maxPercent = maxPct,
            minAmountGs = minVal,
            maxAmountGs = maxVal,
            suggestedMidGs = (minVal + maxVal) / 2,
            legalBasis = basis
        )
    }
}
