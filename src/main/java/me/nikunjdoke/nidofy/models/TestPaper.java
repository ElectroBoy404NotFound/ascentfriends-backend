package me.nikunjdoke.nidofy.models;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.time.LocalDate;

import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;

@Entity
@Table(name = "test_papers")
public class TestPaper {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "subject_id", nullable = false)
	private Subject subject;

	/** Subjects beyond the primary one above (mock tests can span several). */
	@ManyToMany
	@JoinTable(name = "test_paper_subjects", joinColumns = @JoinColumn(name = "test_paper_id"), inverseJoinColumns = @JoinColumn(name = "subject_id"))
	@BatchSize(size = 50)
	private Set<Subject> extraSubjects = new LinkedHashSet<>();

	@ManyToMany
	@JoinTable(name = "test_paper_chapters", joinColumns = @JoinColumn(name = "test_paper_id"), inverseJoinColumns = @JoinColumn(name = "chapter_id"))
	@BatchSize(size = 50)
	private Set<Chapter> chapters = new LinkedHashSet<>();

	public Set<Subject> getExtraSubjects() {
		return extraSubjects;
	}

	public Set<Chapter> getChapters() {
		return chapters;
	}

	@Column(nullable = false, length = 200)
	private String title;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "exam_type", nullable = false, length = 30)
	private ExamType examType = ExamType.OTHER;

	/** Free text such as "2025-26" */
	@Column(name = "academic_year", length = 20)
	private String academicYear;

	@Column(name = "exam_date")
	private LocalDate examDate;

	@Column(name = "max_marks")
	private Integer maxMarks;

	@Column(length = 1000)
	private String description;

	@ManyToOne(fetch = FetchType.LAZY)
	@OnDelete(action = OnDeleteAction.SET_NULL)
	@JoinColumn(name = "uploaded_by")
	private User uploadedBy;

	@OneToMany(mappedBy = "testPaper", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("kind ASC, pageNumber ASC")
	@BatchSize(size = 50)
	private List<TestPaperPage> pages = new ArrayList<>();

	@CreationTimestamp
	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Subject getSubject() {
		return subject;
	}

	public void setSubject(Subject subject) {
		this.subject = subject;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public ExamType getExamType() {
		return examType;
	}

	public void setExamType(ExamType examType) {
		this.examType = examType;
	}

	public String getAcademicYear() {
		return academicYear;
	}

	public void setAcademicYear(String academicYear) {
		this.academicYear = academicYear;
	}

	public LocalDate getExamDate() {
		return examDate;
	}

	public void setExamDate(LocalDate examDate) {
		this.examDate = examDate;
	}

	public Integer getMaxMarks() {
		return maxMarks;
	}

	public void setMaxMarks(Integer maxMarks) {
		this.maxMarks = maxMarks;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public User getUploadedBy() {
		return uploadedBy;
	}

	public void setUploadedBy(User uploadedBy) {
		this.uploadedBy = uploadedBy;
	}

	public List<TestPaperPage> getPages() {
		return pages;
	}

	public void setPages(List<TestPaperPage> pages) {
		this.pages = pages;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

}
