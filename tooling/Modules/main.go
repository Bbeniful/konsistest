package main

import (
	"context"
	"fmt"
	"os"
	"path/filepath"
	"strings"

	"github.com/mark3labs/mcp-go/mcp"
	"github.com/mark3labs/mcp-go/server"
)

func main() {
	s := server.NewMCPServer("module-counter", "1.0.0")

	tool := mcp.NewTool("list_modules",
		mcp.WithDescription("List Gradle modules in a project directory"),
		mcp.WithString("path",
			mcp.Required(),
			mcp.Description("Absolute path to the project root"),
		),
	)

	s.AddTool(tool, func(ctx context.Context, req mcp.CallToolRequest) (*mcp.CallToolResult, error) {
		path, err := req.RequireString("path")
		if err != nil {
			return mcp.NewToolResultError(err.Error()), nil
		}

		var modules []string
		walkErr := filepath.WalkDir(path, func(p string, d os.DirEntry, err error) error {
			if err != nil {
				return nil
			}
			if !d.IsDir() && (d.Name() == "build.gradle.kts" || d.Name() == "build.gradle") {
				rel, _ := filepath.Rel(path, filepath.Dir(p))
				if rel != "." {
					modules = append(modules, rel)
				}
			}
			return nil
		})

		if walkErr != nil {
			return mcp.NewToolResultError(fmt.Sprintf("cannot walk %s: %v", path, walkErr)), nil
		}

		result := fmt.Sprintf("Found %d modules:\n%s",
			len(modules), strings.Join(modules, "\n"))
		return mcp.NewToolResultText(result), nil
	})

	server.ServeStdio(s)
}
