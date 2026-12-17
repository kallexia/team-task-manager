WITH demo_tasks (n, title, description) AS (
    VALUES
        (1, 'Prepare client project brief', 'Document client requirements and project objectives.'),
        (2, 'Design homepage wireframes', 'Create wireframes for the main website pages.'),
        (3, 'Create brand identity assets', 'Prepare logos, typography and color palettes.'),
        (4, 'Review client feedback', 'Consolidate feedback and identify required revisions.'),
        (5, 'Implement responsive landing page', 'Build a landing page for desktop and mobile devices.'),
        (6, 'Prepare marketing campaign assets', 'Create visual assets for the upcoming campaign.'),
        (7, 'Resolve mobile layout issues', 'Investigate and correct responsive layout problems.'),
        (8, 'Organize shared project files', 'Structure project resources and remove duplicates.'),
        (9, 'Prepare weekly project report', 'Summarize progress, risks and upcoming milestones.'),
        (10, 'Perform website accessibility review', 'Review navigation, contrast and accessibility.'),
        (11, 'Update client presentation', 'Include the latest design concepts and project progress.'),
        (12, 'Prepare project handover documentation', 'Document deliverables and maintenance instructions.'),
        (13, 'Review website content', 'Check website text for consistency and accuracy.'),
        (14, 'Optimize website performance', 'Improve image loading and page responsiveness.'),
        (15, 'Create social media templates', 'Prepare reusable templates for digital campaigns.'),
        (16, 'Validate contact form', 'Verify form submission and validation behavior.'),
        (17, 'Prepare design approval package', 'Collect design deliverables for client approval.'),
        (18, 'Update project delivery schedule', 'Review milestones and adjust delivery dates.'),
        (19, 'Conduct competitor research', 'Analyze competing websites and digital products.'),
        (20, 'Create interactive prototype', 'Build a prototype demonstrating the main user flows.'),
        (21, 'Review typography guidelines', 'Verify consistent typography across deliverables.'),
        (22, 'Prepare product launch checklist', 'Identify all activities required before launch.'),
        (23, 'Investigate staging environment issue', 'Identify the cause of the staging deployment problem.'),
        (24, 'Export final design assets', 'Prepare approved assets in the required formats.'),
        (25, 'Perform browser compatibility testing', 'Verify functionality across supported browsers.'),
        (26, 'Update website navigation', 'Improve the navigation structure based on feedback.'),
        (27, 'Prepare campaign performance report', 'Summarize campaign engagement and results.'),
        (28, 'Review project scope changes', 'Assess the impact of requested scope changes.'),
        (29, 'Create reusable UI components', 'Develop consistent components for future projects.'),
        (30, 'Verify analytics integration', 'Check that tracking events are recorded correctly.'),
        (31, 'Prepare client meeting agenda', 'Organize discussion topics and open questions.'),
        (32, 'Resolve image optimization issues', 'Reduce image sizes without compromising quality.'),
        (33, 'Review quality assurance results', 'Evaluate reported defects and prioritize fixes.'),
        (34, 'Prepare design system documentation', 'Document reusable components and design standards.'),
        (35, 'Configure staging website', 'Prepare the environment for client acceptance testing.'),
        (36, 'Create email campaign template', 'Design a reusable responsive email template.'),
        (37, 'Perform final content validation', 'Verify approved content before publication.'),
        (38, 'Prepare project retrospective', 'Collect lessons learned and improvement opportunities.'),
        (39, 'Archive completed project deliverables', 'Store approved deliverables in the shared archive.'),
        (40, 'Prepare next sprint backlog', 'Organize requirements and prioritize upcoming tasks.')
),
classified_tasks AS (
    SELECT *,
        CASE
            WHEN (n - 1) % 20 < 6 THEN 'TODO'
            WHEN (n - 1) % 20 < 12 THEN 'IN_PROGRESS'
            WHEN (n - 1) % 20 < 15 THEN 'BLOCKED'
            ELSE 'DONE'
        END AS status,
        CASE
            WHEN (n * 7) % 20 < 6 THEN 'HIGH'
            WHEN (n * 7) % 20 < 15 THEN 'MEDIUM'
            ELSE 'LOW'
        END AS priority
    FROM demo_tasks
)
INSERT INTO tasks (
    title,
    description,
    status,
    priority,
    deadline,
    assignee_id,
    created_by_id,
    created_at
)
SELECT
    title,
    description,
    status,
    priority,
    CURRENT_DATE + ((n % 15) - 5),
    CASE
        WHEN n % 2 = 0
            THEN '413150e8-9a40-48aa-930f-09c7ddbc1c5b'
        ELSE 'ae52091e-0d6c-4e86-be5c-c4fb618fbc3b'
    END,
    '4cf095f7-4d22-4359-8a49-e5fbec622a7a',
    CURRENT_TIMESTAMP - INTERVAL '20 days'
        + n * INTERVAL '2 hours'
FROM classified_tasks;