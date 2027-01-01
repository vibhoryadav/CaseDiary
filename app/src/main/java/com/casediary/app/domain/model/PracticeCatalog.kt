package com.casediary.app.domain.model

import androidx.annotation.StringRes
import com.casediary.app.R

enum class PracticeSector(
    val storageKey: String,
    @StringRes val titleRes: Int,
    @StringRes val shortTitleRes: Int,
) {
    BUSINESS_FINANCE_TECH(
        storageKey = "business_finance_tech",
        titleRes = R.string.sector_business_finance_tech,
        shortTitleRes = R.string.sector_short_business,
    ),
    LITIGATION_DISPUTES(
        storageKey = "litigation_disputes",
        titleRes = R.string.sector_litigation_disputes,
        shortTitleRes = R.string.sector_short_litigation,
    ),
    PERSONAL_FAMILY_PROPERTY(
        storageKey = "personal_family_property",
        titleRes = R.string.sector_personal_family_property,
        shortTitleRes = R.string.sector_short_personal,
    ),
    GOVERNMENT_PUBLIC_REGULATORY(
        storageKey = "government_public_regulatory",
        titleRes = R.string.sector_government_public_regulatory,
        shortTitleRes = R.string.sector_short_government,
    ),
    ;

    companion object {
        fun fromStorageKey(key: String?): PracticeSector? {
            if (key.isNullOrBlank()) return null
            return entries.firstOrNull { it.storageKey.equals(key.trim(), ignoreCase = true) }
        }
    }
}

enum class PracticeArea(
    val storageKey: String,
    val sector: PracticeSector,
    @StringRes val titleRes: Int,
    @StringRes val shortTitleRes: Int,
    @StringRes val descriptionRes: Int,
) {
    // Business, Finance & Tech (10)
    CORPORATE(
        storageKey = "corporate",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_corporate_title,
        shortTitleRes = R.string.practice_corporate_short,
        descriptionRes = R.string.practice_corporate_desc,
    ),
    MERGERS_ACQUISITIONS(
        storageKey = "mergers_acquisitions",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_ma_title,
        shortTitleRes = R.string.practice_ma_short,
        descriptionRes = R.string.practice_ma_desc,
    ),
    TAX(
        storageKey = "tax",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_tax_title,
        shortTitleRes = R.string.practice_tax_short,
        descriptionRes = R.string.practice_tax_desc,
    ),
    SECURITIES_CAPITAL_MARKETS(
        storageKey = "securities_capital_markets",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_securities_title,
        shortTitleRes = R.string.practice_securities_short,
        descriptionRes = R.string.practice_securities_desc,
    ),
    BANKRUPTCY_INSOLVENCY(
        storageKey = "bankruptcy_insolvency",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_bankruptcy_title,
        shortTitleRes = R.string.practice_bankruptcy_short,
        descriptionRes = R.string.practice_bankruptcy_desc,
    ),
    BANKING_FINANCE(
        storageKey = "banking_finance",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_banking_title,
        shortTitleRes = R.string.practice_banking_short,
        descriptionRes = R.string.practice_banking_desc,
    ),
    INTELLECTUAL_PROPERTY(
        storageKey = "intellectual_property",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_ip_title,
        shortTitleRes = R.string.practice_ip_short,
        descriptionRes = R.string.practice_ip_desc,
    ),
    TECHNOLOGY_DATA_PRIVACY(
        storageKey = "technology_data_privacy",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_tech_privacy_title,
        shortTitleRes = R.string.practice_tech_privacy_short,
        descriptionRes = R.string.practice_tech_privacy_desc,
    ),
    ENTERTAINMENT_MEDIA(
        storageKey = "entertainment_media",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_entertainment_title,
        shortTitleRes = R.string.practice_entertainment_short,
        descriptionRes = R.string.practice_entertainment_desc,
    ),
    SPORTS(
        storageKey = "sports",
        sector = PracticeSector.BUSINESS_FINANCE_TECH,
        titleRes = R.string.practice_sports_title,
        shortTitleRes = R.string.practice_sports_short,
        descriptionRes = R.string.practice_sports_desc,
    ),

    // Litigation, Criminal & Dispute Resolution (7)
    CIVIL_LITIGATION(
        storageKey = "civil_litigation",
        sector = PracticeSector.LITIGATION_DISPUTES,
        titleRes = R.string.practice_civil_title,
        shortTitleRes = R.string.practice_civil_short,
        descriptionRes = R.string.practice_civil_desc,
    ),
    CRIMINAL_DEFENSE(
        storageKey = "criminal_defense",
        sector = PracticeSector.LITIGATION_DISPUTES,
        titleRes = R.string.practice_criminal_defense_title,
        shortTitleRes = R.string.practice_criminal_defense_short,
        descriptionRes = R.string.practice_criminal_defense_desc,
    ),
    PROSECUTOR(
        storageKey = "prosecutor",
        sector = PracticeSector.LITIGATION_DISPUTES,
        titleRes = R.string.practice_prosecutor_title,
        shortTitleRes = R.string.practice_prosecutor_short,
        descriptionRes = R.string.practice_prosecutor_desc,
    ),
    PERSONAL_INJURY(
        storageKey = "personal_injury",
        sector = PracticeSector.LITIGATION_DISPUTES,
        titleRes = R.string.practice_personal_injury_title,
        shortTitleRes = R.string.practice_personal_injury_short,
        descriptionRes = R.string.practice_personal_injury_desc,
    ),
    MEDICAL_MALPRACTICE(
        storageKey = "medical_malpractice",
        sector = PracticeSector.LITIGATION_DISPUTES,
        titleRes = R.string.practice_med_mal_title,
        shortTitleRes = R.string.practice_med_mal_short,
        descriptionRes = R.string.practice_med_mal_desc,
    ),
    APPELLATE(
        storageKey = "appellate",
        sector = PracticeSector.LITIGATION_DISPUTES,
        titleRes = R.string.practice_appellate_title,
        shortTitleRes = R.string.practice_appellate_short,
        descriptionRes = R.string.practice_appellate_desc,
    ),
    ARBITRATION_MEDIATION(
        storageKey = "arbitration_mediation",
        sector = PracticeSector.LITIGATION_DISPUTES,
        titleRes = R.string.practice_arbitration_title,
        shortTitleRes = R.string.practice_arbitration_short,
        descriptionRes = R.string.practice_arbitration_desc,
    ),

    // Personal, Family & Property (6)
    FAMILY(
        storageKey = "family",
        sector = PracticeSector.PERSONAL_FAMILY_PROPERTY,
        titleRes = R.string.practice_family_title,
        shortTitleRes = R.string.practice_family_short,
        descriptionRes = R.string.practice_family_desc,
    ),
    ESTATE_PROBATE(
        storageKey = "estate_probate",
        sector = PracticeSector.PERSONAL_FAMILY_PROPERTY,
        titleRes = R.string.practice_estate_probate_title,
        shortTitleRes = R.string.practice_estate_probate_short,
        descriptionRes = R.string.practice_estate_probate_desc,
    ),
    REAL_ESTATE_PROPERTY(
        storageKey = "real_estate_property",
        sector = PracticeSector.PERSONAL_FAMILY_PROPERTY,
        titleRes = R.string.practice_real_estate_title,
        shortTitleRes = R.string.practice_real_estate_short,
        descriptionRes = R.string.practice_real_estate_desc,
    ),
    IMMIGRATION(
        storageKey = "immigration",
        sector = PracticeSector.PERSONAL_FAMILY_PROPERTY,
        titleRes = R.string.practice_immigration_title,
        shortTitleRes = R.string.practice_immigration_short,
        descriptionRes = R.string.practice_immigration_desc,
    ),
    CONSUMER_PROTECTION(
        storageKey = "consumer_protection",
        sector = PracticeSector.PERSONAL_FAMILY_PROPERTY,
        titleRes = R.string.practice_consumer_title,
        shortTitleRes = R.string.practice_consumer_short,
        descriptionRes = R.string.practice_consumer_desc,
    ),
    ELDER_LAW(
        storageKey = "elder_law",
        sector = PracticeSector.PERSONAL_FAMILY_PROPERTY,
        titleRes = R.string.practice_elder_title,
        shortTitleRes = R.string.practice_elder_short,
        descriptionRes = R.string.practice_elder_desc,
    ),

    // Government, Regulatory & Public Interest (9)
    CONSTITUTIONAL(
        storageKey = "constitutional",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_constitutional_title,
        shortTitleRes = R.string.practice_constitutional_short,
        descriptionRes = R.string.practice_constitutional_desc,
    ),
    ADMINISTRATIVE_REGULATORY(
        storageKey = "administrative_regulatory",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_admin_regulatory_title,
        shortTitleRes = R.string.practice_admin_regulatory_short,
        descriptionRes = R.string.practice_admin_regulatory_desc,
    ),
    ENVIRONMENTAL(
        storageKey = "environmental",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_environmental_title,
        shortTitleRes = R.string.practice_environmental_short,
        descriptionRes = R.string.practice_environmental_desc,
    ),
    LABOR_EMPLOYMENT(
        storageKey = "labor_employment",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_labor_employment_title,
        shortTitleRes = R.string.practice_labor_employment_short,
        descriptionRes = R.string.practice_labor_employment_desc,
    ),
    MILITARY_JAG(
        storageKey = "military_jag",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_military_jag_title,
        shortTitleRes = R.string.practice_military_jag_short,
        descriptionRes = R.string.practice_military_jag_desc,
    ),
    HUMAN_RIGHTS_PUBLIC_INTEREST(
        storageKey = "human_rights_public_interest",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_human_rights_title,
        shortTitleRes = R.string.practice_human_rights_short,
        descriptionRes = R.string.practice_human_rights_desc,
    ),
    INTERNATIONAL_LAW(
        storageKey = "international_law",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_international_title,
        shortTitleRes = R.string.practice_international_short,
        descriptionRes = R.string.practice_international_desc,
    ),
    ADMIRALTY_MARITIME(
        storageKey = "admiralty_maritime",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_admiralty_title,
        shortTitleRes = R.string.practice_admiralty_short,
        descriptionRes = R.string.practice_admiralty_desc,
    ),
    AVIATION(
        storageKey = "aviation",
        sector = PracticeSector.GOVERNMENT_PUBLIC_REGULATORY,
        titleRes = R.string.practice_aviation_title,
        shortTitleRes = R.string.practice_aviation_short,
        descriptionRes = R.string.practice_aviation_desc,
    ),
    ;

    companion object {
        fun fromStorageKey(key: String?): PracticeArea? {
            if (key.isNullOrBlank()) return null
            return entries.firstOrNull { it.storageKey.equals(key.trim(), ignoreCase = true) }
        }

        fun areasForSector(sector: PracticeSector): List<PracticeArea> =
            entries.filter { it.sector == sector }
    }
}

enum class PracticeTerminologyMode {
    DEFAULT_GENERAL,
    BUSINESS_CORPORATE,
    LITIGATION_ADR,
    PERSONAL_PROPERTY,
    GOVERNMENT_REGULATORY,
}

data class PracticeFormTextSpec(
    @StringRes val addHeaderRes: Int,
    @StringRes val editHeaderRes: Int,
    @StringRes val titleLabelRes: Int,
    @StringRes val titlePlaceholderRes: Int,
    @StringRes val titleRequiredErrorRes: Int,
    @StringRes val forumLabelRes: Int,
    @StringRes val forumPlaceholderRes: Int,
    @StringRes val forumRequiredErrorRes: Int,
    @StringRes val activeDateLabelRes: Int,
    @StringRes val closedDateLabelRes: Int,
    @StringRes val numberLabelRes: Int,
    @StringRes val numberPlaceholderRes: Int,
    @StringRes val refIdLabelRes: Int,
    @StringRes val refIdPlaceholderRes: Int,
    @StringRes val roomLabelRes: Int,
    @StringRes val roomPlaceholderRes: Int,
    @StringRes val stageLabelRes: Int,
    @StringRes val stagePlaceholderRes: Int,
    @StringRes val clientLabelRes: Int,
    @StringRes val clientPlaceholderRes: Int,
    @StringRes val opposingLabelRes: Int,
    @StringRes val opposingPlaceholderRes: Int,
    @StringRes val saveButtonRes: Int,
    @StringRes val updateButtonRes: Int,
    @StringRes val fabActionRes: Int,
    @StringRes val detailForumLabelRes: Int,
    @StringRes val detailRoomLabelRes: Int,
    @StringRes val detailNumberLabelRes: Int,
    @StringRes val detailRefIdLabelRes: Int,
    @StringRes val detailOpposingLabelRes: Int,
    @StringRes val detailActiveDateLabelRes: Int,
    @StringRes val detailClosedDateLabelRes: Int,
    @StringRes val recordActionRes: Int,
    @StringRes val historyHeadingRes: Int,
    @StringRes val movingDateTemplateRes: Int,
    @StringRes val whatHappenedLabelRes: Int,
    @StringRes val whatHappenedPlaceholderRes: Int,
    @StringRes val updatedStageLabelRes: Int,
    @StringRes val saveRecordButtonRes: Int,
    @StringRes val copyRefIdActionRes: Int,
    @StringRes val copiedRefIdFeedbackRes: Int,
)

object PracticeCatalog {

    fun terminologyModeFor(
        sector: PracticeSector?,
        area: PracticeArea?,
    ): PracticeTerminologyMode {
        val effectiveSector = area?.sector ?: sector ?: return PracticeTerminologyMode.DEFAULT_GENERAL
        return when (effectiveSector) {
            PracticeSector.BUSINESS_FINANCE_TECH -> PracticeTerminologyMode.BUSINESS_CORPORATE
            PracticeSector.LITIGATION_DISPUTES -> PracticeTerminologyMode.LITIGATION_ADR
            PracticeSector.PERSONAL_FAMILY_PROPERTY -> PracticeTerminologyMode.PERSONAL_PROPERTY
            PracticeSector.GOVERNMENT_PUBLIC_REGULATORY -> PracticeTerminologyMode.GOVERNMENT_REGULATORY
        }
    }

    fun formTextSpecFor(
        sector: PracticeSector?,
        area: PracticeArea?,
    ): PracticeFormTextSpec = when (terminologyModeFor(sector, area)) {
        PracticeTerminologyMode.DEFAULT_GENERAL,
        PracticeTerminologyMode.LITIGATION_ADR -> PracticeFormTextSpec(
            addHeaderRes = R.string.title_add_case,
            editHeaderRes = R.string.title_edit_case,
            titleLabelRes = R.string.field_case_title_label,
            titlePlaceholderRes = if (area == PracticeArea.ARBITRATION_MEDIATION) {
                R.string.placeholder_title_arbitration
            } else {
                R.string.field_case_title_placeholder
            },
            titleRequiredErrorRes = R.string.error_case_title_required,
            forumLabelRes = R.string.field_court_label,
            forumPlaceholderRes = if (area == PracticeArea.ARBITRATION_MEDIATION) {
                R.string.placeholder_forum_arbitration
            } else {
                R.string.field_court_placeholder
            },
            forumRequiredErrorRes = R.string.error_court_required,
            activeDateLabelRes = R.string.field_next_hearing_date_required,
            closedDateLabelRes = R.string.field_last_hearing_date_required,
            numberLabelRes = R.string.field_case_number_label,
            numberPlaceholderRes = R.string.field_case_number_placeholder,
            refIdLabelRes = R.string.field_cnr_label,
            refIdPlaceholderRes = R.string.field_cnr_placeholder,
            roomLabelRes = R.string.field_court_room_label,
            roomPlaceholderRes = R.string.field_court_room_placeholder,
            stageLabelRes = R.string.field_stage_label,
            stagePlaceholderRes = R.string.field_stage_placeholder,
            clientLabelRes = R.string.field_client_name_label,
            clientPlaceholderRes = R.string.field_client_name_placeholder,
            opposingLabelRes = R.string.field_opposing_counsel_label,
            opposingPlaceholderRes = R.string.field_opposing_counsel_placeholder,
            saveButtonRes = R.string.action_save_case,
            updateButtonRes = R.string.action_update_case,
            fabActionRes = R.string.action_add_case,
            detailForumLabelRes = R.string.label_court,
            detailRoomLabelRes = R.string.label_court_room,
            detailNumberLabelRes = R.string.label_case_number,
            detailRefIdLabelRes = R.string.label_cnr_number,
            detailOpposingLabelRes = R.string.label_opposing_counsel,
            detailActiveDateLabelRes = R.string.label_next_hearing_date,
            detailClosedDateLabelRes = R.string.label_last_hearing_date,
            recordActionRes = R.string.action_record_hearing,
            historyHeadingRes = R.string.heading_hearing_history,
            movingDateTemplateRes = R.string.hearing_moving_to_history,
            whatHappenedLabelRes = R.string.field_what_happened_label,
            whatHappenedPlaceholderRes = R.string.field_what_happened_placeholder,
            updatedStageLabelRes = R.string.field_updated_stage_label,
            saveRecordButtonRes = R.string.action_save_hearing,
            copyRefIdActionRes = R.string.action_copy_cnr,
            copiedRefIdFeedbackRes = R.string.feedback_cnr_copied,
        )

        PracticeTerminologyMode.BUSINESS_CORPORATE -> PracticeFormTextSpec(
            addHeaderRes = R.string.title_add_matter,
            editHeaderRes = R.string.title_edit_matter,
            titleLabelRes = R.string.field_matter_title_label,
            titlePlaceholderRes = R.string.placeholder_title_corporate,
            titleRequiredErrorRes = R.string.error_matter_title_required,
            forumLabelRes = R.string.field_authority_forum_label,
            forumPlaceholderRes = R.string.placeholder_forum_corporate,
            forumRequiredErrorRes = R.string.error_authority_forum_required,
            activeDateLabelRes = R.string.field_next_deadline_date_required,
            closedDateLabelRes = R.string.field_last_milestone_date_required,
            numberLabelRes = R.string.field_matter_number_label,
            numberPlaceholderRes = R.string.placeholder_number_corporate,
            refIdLabelRes = R.string.field_filing_id_label,
            refIdPlaceholderRes = R.string.placeholder_ref_corporate,
            roomLabelRes = R.string.field_bench_desk_label,
            roomPlaceholderRes = R.string.placeholder_room_corporate,
            stageLabelRes = R.string.field_matter_stage_label,
            stagePlaceholderRes = R.string.placeholder_stage_corporate,
            clientLabelRes = R.string.field_client_entity_label,
            clientPlaceholderRes = R.string.placeholder_client_corporate,
            opposingLabelRes = R.string.field_counterparty_counsel_label,
            opposingPlaceholderRes = R.string.placeholder_opposing_corporate,
            saveButtonRes = R.string.action_save_matter,
            updateButtonRes = R.string.action_update_matter,
            fabActionRes = R.string.action_add_matter,
            detailForumLabelRes = R.string.label_authority_forum,
            detailRoomLabelRes = R.string.label_bench_desk,
            detailNumberLabelRes = R.string.label_matter_number,
            detailRefIdLabelRes = R.string.label_filing_id,
            detailOpposingLabelRes = R.string.label_counterparty_counsel,
            detailActiveDateLabelRes = R.string.label_next_deadline_date,
            detailClosedDateLabelRes = R.string.label_last_milestone_date,
            recordActionRes = R.string.action_record_milestone,
            historyHeadingRes = R.string.heading_matter_history,
            movingDateTemplateRes = R.string.milestone_moving_to_history,
            whatHappenedLabelRes = R.string.field_milestone_summary_label,
            whatHappenedPlaceholderRes = R.string.placeholder_milestone_corporate,
            updatedStageLabelRes = R.string.field_updated_stage_label,
            saveRecordButtonRes = R.string.action_save_milestone,
            copyRefIdActionRes = R.string.action_copy_filing_id,
            copiedRefIdFeedbackRes = R.string.feedback_filing_id_copied,
        )

        PracticeTerminologyMode.PERSONAL_PROPERTY -> PracticeFormTextSpec(
            addHeaderRes = R.string.title_add_matter,
            editHeaderRes = R.string.title_edit_matter,
            titleLabelRes = R.string.field_matter_title_label,
            titlePlaceholderRes = R.string.placeholder_title_personal,
            titleRequiredErrorRes = R.string.error_matter_title_required,
            forumLabelRes = R.string.field_forum_registry_label,
            forumPlaceholderRes = R.string.placeholder_forum_personal,
            forumRequiredErrorRes = R.string.error_forum_registry_required,
            activeDateLabelRes = R.string.field_next_appointment_date_required,
            closedDateLabelRes = R.string.field_last_milestone_date_required,
            numberLabelRes = R.string.field_matter_number_label,
            numberPlaceholderRes = R.string.placeholder_number_personal,
            refIdLabelRes = R.string.field_filing_id_label,
            refIdPlaceholderRes = R.string.placeholder_ref_personal,
            roomLabelRes = R.string.field_court_room_label,
            roomPlaceholderRes = R.string.placeholder_room_personal,
            stageLabelRes = R.string.field_matter_stage_label,
            stagePlaceholderRes = R.string.placeholder_stage_personal,
            clientLabelRes = R.string.field_client_name_label,
            clientPlaceholderRes = R.string.field_client_name_placeholder,
            opposingLabelRes = R.string.field_counterparty_counsel_label,
            opposingPlaceholderRes = R.string.placeholder_opposing_personal,
            saveButtonRes = R.string.action_save_matter,
            updateButtonRes = R.string.action_update_matter,
            fabActionRes = R.string.action_add_matter,
            detailForumLabelRes = R.string.label_forum_registry,
            detailRoomLabelRes = R.string.label_court_room,
            detailNumberLabelRes = R.string.label_matter_number,
            detailRefIdLabelRes = R.string.label_filing_id,
            detailOpposingLabelRes = R.string.label_counterparty_counsel,
            detailActiveDateLabelRes = R.string.label_next_appointment_date,
            detailClosedDateLabelRes = R.string.label_last_milestone_date,
            recordActionRes = R.string.action_record_milestone,
            historyHeadingRes = R.string.heading_matter_history,
            movingDateTemplateRes = R.string.milestone_moving_to_history,
            whatHappenedLabelRes = R.string.field_milestone_summary_label,
            whatHappenedPlaceholderRes = R.string.placeholder_milestone_personal,
            updatedStageLabelRes = R.string.field_updated_stage_label,
            saveRecordButtonRes = R.string.action_save_milestone,
            copyRefIdActionRes = R.string.action_copy_filing_id,
            copiedRefIdFeedbackRes = R.string.feedback_filing_id_copied,
        )

        PracticeTerminologyMode.GOVERNMENT_REGULATORY -> PracticeFormTextSpec(
            addHeaderRes = R.string.title_add_matter,
            editHeaderRes = R.string.title_edit_matter,
            titleLabelRes = R.string.field_matter_title_label,
            titlePlaceholderRes = R.string.placeholder_title_government,
            titleRequiredErrorRes = R.string.error_matter_title_required,
            forumLabelRes = R.string.field_agency_tribunal_label,
            forumPlaceholderRes = R.string.placeholder_forum_government,
            forumRequiredErrorRes = R.string.error_agency_tribunal_required,
            activeDateLabelRes = R.string.field_next_deadline_date_required,
            closedDateLabelRes = R.string.field_last_milestone_date_required,
            numberLabelRes = R.string.field_matter_number_label,
            numberPlaceholderRes = R.string.placeholder_number_government,
            refIdLabelRes = R.string.field_filing_id_label,
            refIdPlaceholderRes = R.string.placeholder_ref_government,
            roomLabelRes = R.string.field_bench_desk_label,
            roomPlaceholderRes = R.string.placeholder_room_government,
            stageLabelRes = R.string.field_matter_stage_label,
            stagePlaceholderRes = R.string.placeholder_stage_government,
            clientLabelRes = R.string.field_client_entity_label,
            clientPlaceholderRes = R.string.placeholder_client_government,
            opposingLabelRes = R.string.field_opposing_agency_label,
            opposingPlaceholderRes = R.string.placeholder_opposing_government,
            saveButtonRes = R.string.action_save_matter,
            updateButtonRes = R.string.action_update_matter,
            fabActionRes = R.string.action_add_matter,
            detailForumLabelRes = R.string.label_agency_tribunal,
            detailRoomLabelRes = R.string.label_bench_desk,
            detailNumberLabelRes = R.string.label_matter_number,
            detailRefIdLabelRes = R.string.label_filing_id,
            detailOpposingLabelRes = R.string.label_opposing_agency,
            detailActiveDateLabelRes = R.string.label_next_deadline_date,
            detailClosedDateLabelRes = R.string.label_last_milestone_date,
            recordActionRes = R.string.action_record_milestone,
            historyHeadingRes = R.string.heading_matter_history,
            movingDateTemplateRes = R.string.milestone_moving_to_history,
            whatHappenedLabelRes = R.string.field_milestone_summary_label,
            whatHappenedPlaceholderRes = R.string.placeholder_milestone_government,
            updatedStageLabelRes = R.string.field_updated_stage_label,
            saveRecordButtonRes = R.string.action_save_milestone,
            copyRefIdActionRes = R.string.action_copy_filing_id,
            copiedRefIdFeedbackRes = R.string.feedback_filing_id_copied,
        )
    }

    fun stageResIdsFor(
        sector: PracticeSector?,
        area: PracticeArea?,
    ): List<Int> = when (area) {
        PracticeArea.CORPORATE,
        PracticeArea.BANKING_FINANCE -> listOf(
            R.string.stage_term_sheet,
            R.string.stage_drafting,
            R.string.stage_compliance_review,
            R.string.stage_board_approval,
            R.string.stage_closing,
        )
        PracticeArea.MERGERS_ACQUISITIONS,
        PracticeArea.SECURITIES_CAPITAL_MARKETS -> listOf(
            R.string.stage_term_sheet,
            R.string.stage_due_diligence,
            R.string.stage_definitive_docs,
            R.string.stage_regulatory_clearance,
            R.string.stage_closing,
        )
        PracticeArea.TAX -> listOf(
            R.string.stage_audit_notice,
            R.string.stage_submission,
            R.string.stage_chip_arguments,
            R.string.stage_assessment,
            R.string.stage_appeal_tribunal,
        )
        PracticeArea.BANKRUPTCY_INSOLVENCY -> listOf(
            R.string.stage_petition_moratorium,
            R.string.stage_claims_committee,
            R.string.stage_resolution_plan,
            R.string.stage_chip_orders,
            R.string.stage_discharge,
        )
        PracticeArea.INTELLECTUAL_PROPERTY -> listOf(
            R.string.stage_clearance_search,
            R.string.stage_application_filed,
            R.string.stage_office_action,
            R.string.stage_opposition,
            R.string.stage_grant_registration,
        )
        PracticeArea.TECHNOLOGY_DATA_PRIVACY,
        PracticeArea.ENTERTAINMENT_MEDIA,
        PracticeArea.SPORTS -> listOf(
            R.string.stage_drafting,
            R.string.stage_redline_negotiation,
            R.string.stage_compliance_review,
            R.string.stage_execution,
            R.string.stage_renewal,
        )
        PracticeArea.CRIMINAL_DEFENSE,
        PracticeArea.PROSECUTOR -> listOf(
            R.string.stage_complaint_fir,
            R.string.stage_bail_remand,
            R.string.stage_charges,
            R.string.stage_chip_evidence,
            R.string.stage_chip_cross_exam,
            R.string.stage_chip_arguments,
            R.string.stage_chip_orders,
        )
        PracticeArea.APPELLATE -> listOf(
            R.string.stage_leave_notice,
            R.string.stage_record_prep,
            R.string.stage_opening_brief,
            R.string.stage_reply_brief,
            R.string.stage_oral_argument,
            R.string.stage_chip_orders,
        )
        PracticeArea.ARBITRATION_MEDIATION -> listOf(
            R.string.stage_adr_invocation,
            R.string.stage_claim_statement,
            R.string.stage_defence_pleadings,
            R.string.stage_tribunal_hearing,
            R.string.stage_award_settlement,
        )
        PracticeArea.PERSONAL_INJURY,
        PracticeArea.MEDICAL_MALPRACTICE -> listOf(
            R.string.stage_demand_notice,
            R.string.stage_discovery_records,
            R.string.stage_expert_review,
            R.string.stage_adr_mediation,
            R.string.stage_trial_hearing,
        )
        PracticeArea.FAMILY,
        PracticeArea.ESTATE_PROBATE,
        PracticeArea.CONSUMER_PROTECTION,
        PracticeArea.ELDER_LAW -> listOf(
            R.string.stage_intake_filing,
            R.string.stage_chip_notice,
            R.string.stage_adr_mediation,
            R.string.stage_chip_evidence,
            R.string.stage_chip_orders,
        )
        PracticeArea.REAL_ESTATE_PROPERTY -> listOf(
            R.string.stage_title_search,
            R.string.stage_drafting,
            R.string.stage_zoning_permits,
            R.string.stage_closing,
            R.string.stage_registration,
        )
        PracticeArea.IMMIGRATION -> listOf(
            R.string.stage_intake_filing,
            R.string.stage_biometrics,
            R.string.stage_rfe_query,
            R.string.stage_interview,
            R.string.stage_decision_approval,
        )
        PracticeArea.CONSTITUTIONAL,
        PracticeArea.HUMAN_RIGHTS_PUBLIC_INTEREST -> listOf(
            R.string.stage_chip_admission,
            R.string.stage_chip_notice,
            R.string.stage_reply_brief,
            R.string.stage_chip_arguments,
            R.string.stage_chip_orders,
        )
        PracticeArea.ADMINISTRATIVE_REGULATORY,
        PracticeArea.ENVIRONMENTAL,
        PracticeArea.LABOR_EMPLOYMENT,
        PracticeArea.MILITARY_JAG,
        PracticeArea.INTERNATIONAL_LAW,
        PracticeArea.ADMIRALTY_MARITIME,
        PracticeArea.AVIATION -> listOf(
            R.string.stage_intake_filing,
            R.string.stage_compliance_review,
            R.string.stage_tribunal_hearing,
            R.string.stage_regulatory_clearance,
            R.string.stage_chip_orders,
        )
        PracticeArea.CIVIL_LITIGATION, null -> when (sector) {
            PracticeSector.BUSINESS_FINANCE_TECH -> listOf(
                R.string.stage_term_sheet,
                R.string.stage_due_diligence,
                R.string.stage_drafting,
                R.string.stage_regulatory_clearance,
                R.string.stage_closing,
            )
            PracticeSector.PERSONAL_FAMILY_PROPERTY -> listOf(
                R.string.stage_intake_filing,
                R.string.stage_title_search,
                R.string.stage_adr_mediation,
                R.string.stage_rfe_query,
                R.string.stage_closing,
            )
            PracticeSector.GOVERNMENT_PUBLIC_REGULATORY -> listOf(
                R.string.stage_intake_filing,
                R.string.stage_compliance_review,
                R.string.stage_tribunal_hearing,
                R.string.stage_chip_arguments,
                R.string.stage_chip_orders,
            )
            PracticeSector.LITIGATION_DISPUTES, null -> listOf(
                R.string.stage_chip_admission,
                R.string.stage_chip_notice,
                R.string.stage_chip_evidence,
                R.string.stage_chip_cross_exam,
                R.string.stage_chip_arguments,
                R.string.stage_chip_orders,
                R.string.stage_chip_final,
            )
        }
    }

    fun outcomeSnippetResIdsFor(
        sector: PracticeSector?,
        area: PracticeArea?,
    ): List<Int> = when (terminologyModeFor(sector, area)) {
        PracticeTerminologyMode.BUSINESS_CORPORATE -> listOf(
            R.string.outcome_snippet_dd_requested,
            R.string.outcome_snippet_redlines_sent,
            R.string.outcome_snippet_regulatory_filed,
            R.string.outcome_snippet_closing_cleared,
        )
        PracticeTerminologyMode.PERSONAL_PROPERTY -> listOf(
            R.string.outcome_snippet_docs_verified,
            R.string.outcome_snippet_filing_submitted,
            R.string.outcome_snippet_mediation_held,
            R.string.outcome_snippet_query_responded,
        )
        PracticeTerminologyMode.GOVERNMENT_REGULATORY -> listOf(
            R.string.outcome_snippet_compliance_filed,
            R.string.outcome_snippet_agency_heard,
            R.string.outcome_snippet_permit_reviewed,
            R.string.outcome_snippet_orders,
        )
        PracticeTerminologyMode.LITIGATION_ADR,
        PracticeTerminologyMode.DEFAULT_GENERAL -> listOf(
            R.string.outcome_snippet_arguments,
            R.string.outcome_snippet_adjourned,
            R.string.outcome_snippet_notice,
            R.string.outcome_snippet_orders,
        )
    }

    fun checklistTemplateResIdsFor(
        sector: PracticeSector?,
        area: PracticeArea?,
    ): List<Int> = when (area) {
        PracticeArea.CORPORATE,
        PracticeArea.MERGERS_ACQUISITIONS,
        PracticeArea.SECURITIES_CAPITAL_MARKETS,
        PracticeArea.BANKING_FINANCE -> listOf(
            R.string.tmpl_corp_diligence,
            R.string.tmpl_corp_schedules,
            R.string.tmpl_corp_approvals,
            R.string.tmpl_corp_closing_set,
        )
        PracticeArea.TAX,
        PracticeArea.BANKRUPTCY_INSOLVENCY -> listOf(
            R.string.tmpl_tax_reconcile,
            R.string.tmpl_tax_statutory,
            R.string.tmpl_tax_precedents,
            R.string.tmpl_tax_submission,
        )
        PracticeArea.INTELLECTUAL_PROPERTY,
        PracticeArea.TECHNOLOGY_DATA_PRIVACY,
        PracticeArea.ENTERTAINMENT_MEDIA,
        PracticeArea.SPORTS -> listOf(
            R.string.tmpl_ip_clearance,
            R.string.tmpl_ip_claims_spec,
            R.string.tmpl_ip_assignments,
            R.string.tmpl_ip_docket_fees,
        )
        PracticeArea.CRIMINAL_DEFENSE,
        PracticeArea.PROSECUTOR -> listOf(
            R.string.tmpl_crim_disclosure,
            R.string.tmpl_crim_bail_surety,
            R.string.tmpl_crim_witness_cross,
            R.string.tmpl_crim_exhibits,
        )
        PracticeArea.APPELLATE,
        PracticeArea.CONSTITUTIONAL,
        PracticeArea.HUMAN_RIGHTS_PUBLIC_INTEREST -> listOf(
            R.string.tmpl_app_record,
            R.string.tmpl_app_authorities,
            R.string.tmpl_app_chronology,
            R.string.tmpl_app_oral_notes,
        )
        PracticeArea.ARBITRATION_MEDIATION -> listOf(
            R.string.tmpl_adr_clause,
            R.string.tmpl_adr_pleadings,
            R.string.tmpl_adr_bundle,
            R.string.tmpl_adr_terms,
        )
        PracticeArea.CIVIL_LITIGATION,
        PracticeArea.PERSONAL_INJURY,
        PracticeArea.MEDICAL_MALPRACTICE,
        PracticeArea.CONSUMER_PROTECTION -> listOf(
            R.string.tmpl_lit_pleadings,
            R.string.tmpl_lit_evidence_bundle,
            R.string.tmpl_lit_witness_outline,
            R.string.tmpl_lit_client_briefed,
        )
        PracticeArea.FAMILY,
        PracticeArea.ESTATE_PROBATE,
        PracticeArea.ELDER_LAW -> listOf(
            R.string.tmpl_fam_assets_records,
            R.string.tmpl_fam_notices,
            R.string.tmpl_fam_affidavits,
            R.string.tmpl_fam_settlement,
        )
        PracticeArea.REAL_ESTATE_PROPERTY -> listOf(
            R.string.tmpl_prop_title_chain,
            R.string.tmpl_prop_encumbrances,
            R.string.tmpl_prop_zoning,
            R.string.tmpl_prop_closing_stmt,
        )
        PracticeArea.IMMIGRATION -> listOf(
            R.string.tmpl_imm_passport,
            R.string.tmpl_imm_sponsor,
            R.string.tmpl_imm_translations,
            R.string.tmpl_imm_packet,
        )
        PracticeArea.ADMINISTRATIVE_REGULATORY,
        PracticeArea.ENVIRONMENTAL,
        PracticeArea.LABOR_EMPLOYMENT,
        PracticeArea.MILITARY_JAG,
        PracticeArea.INTERNATIONAL_LAW,
        PracticeArea.ADMIRALTY_MARITIME,
        PracticeArea.AVIATION -> listOf(
            R.string.tmpl_reg_statute_rules,
            R.string.tmpl_reg_compliance_log,
            R.string.tmpl_reg_service_notice,
            R.string.tmpl_reg_hearing_bundle,
        )
        null -> when (sector) {
            PracticeSector.BUSINESS_FINANCE_TECH -> listOf(
                R.string.tmpl_corp_diligence,
                R.string.tmpl_corp_schedules,
                R.string.tmpl_corp_approvals,
                R.string.tmpl_corp_closing_set,
            )
            PracticeSector.PERSONAL_FAMILY_PROPERTY -> listOf(
                R.string.tmpl_fam_assets_records,
                R.string.tmpl_fam_notices,
                R.string.tmpl_fam_affidavits,
                R.string.tmpl_fam_settlement,
            )
            PracticeSector.GOVERNMENT_PUBLIC_REGULATORY -> listOf(
                R.string.tmpl_reg_statute_rules,
                R.string.tmpl_reg_compliance_log,
                R.string.tmpl_reg_service_notice,
                R.string.tmpl_reg_hearing_bundle,
            )
            PracticeSector.LITIGATION_DISPUTES, null -> listOf(
                R.string.tmpl_lit_pleadings,
                R.string.tmpl_lit_evidence_bundle,
                R.string.tmpl_lit_witness_outline,
                R.string.tmpl_lit_client_briefed,
            )
        }
    }
}
