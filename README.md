# ATS-Resume-Screening-System
Implemented ATS Resume Screening System with resume parsing, TF-IDF scoring, dynamic JD skill extraction, and React UI
ATS Resume Screening System
Project Overview

The ATS (Applicant Tracking System) Resume Screening System is a web-based application that analyzes resumes and compares them with job descriptions to determine how well a candidate matches a specific role.
The system calculates an ATS score using NLP techniques and provides feedback to improve the resume.

This project helps recruiters quickly identify suitable candidates and helps job seekers improve their resumes.

Key Features
Resume upload and analysis
Job Description (JD) based evaluation
ATS score calculation
Exact skill matching
Semantic similarity using NLP
Feedback for improving resumes
Missing skills detection
Dynamic job role analysis
User-friendly frontend dashboard
Technologies Used
Backend
Java
Spring Boot
Spring Data JPA
REST APIs
PostgreSQL Database
Apache PDFBox (Resume parsing)
NLP & AI Techniques
Tokenization
Stopword Removal
TF-IDF (Term Frequency – Inverse Document Frequency)
Cosine Similarity
Dynamic Skill Extraction
POS Tagging (OpenNLP)
Frontend
React.js
Material UI
Axios
Dashboard UI Components
How the System Works
User uploads a resume (PDF).
User provides a Job Description.
The system extracts text from the resume.
NLP processing is applied.
Skills are extracted from both resume and JD.
Matching algorithm calculates:
Exact Match Score
Semantic Similarity Score
Final ATS Score is generated.
Feedback and missing skills are displayed.
ATS Score Calculation

The score is calculated using:

Exact Skill Matching
TF-IDF based Cosine Similarity
Resume relevance to Job Description

This helps in identifying how well a resume fits the job requirements.

Project Architecture

Frontend (React)
⬇
REST API (Spring Boot)
⬇
Resume Processing + NLP Engine
⬇
Database (PostgreSQL)

Future Improvements
Circular ATS score visualization
Resume ranking system
Multi-role job analysis
Advanced NLP skill detection
Recruiter dashboard
Resume improvement suggestions using AI
Project Status

Backend development completed
Dynamic resume analysis implemented
Frontend integration in progress

Author

Anitha
Computer Science Student
Project: ATS Resume Screening System

GitHub Repository

You can view the project here:
https://github.com/Anitha075/ATS-Resume-Screening-System
